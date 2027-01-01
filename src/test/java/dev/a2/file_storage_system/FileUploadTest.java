package dev.a2.file_storage_system;

import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import dev.a2.file_storage_system.repository.StoredFileRepository;
import dev.a2.file_storage_system.service.ObjectStorageService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ContentDisposition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
class FileUploadTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtEncoder encoder;
    @MockitoSpyBean ObjectStorageService storage;
    @MockitoSpyBean StoredFileRepository files;
    @Value("${app.jwt.issuer}") String issuer;
    @Value("${app.jwt.audience}") String audience;
    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpClient client = HttpClient.newHttpClient();
    private String token;

    @BeforeEach
    void setup() {
        token = createUser(owner);
    }

    private String createUser(UUID id) {
        jdbc.update("insert into users(id,email,password_hash,name) values (?,?, 'test','Upload')",
                id, id + "@example.test");
        var claims = JwtClaimsSet.builder().subject(id.toString()).issuer(issuer)
                .audience(java.util.List.of(audience)).expiresAt(Instant.now().plusSeconds(120)).build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @AfterEach
    void cleanup() {
        client.close();
        for (String key : jdbc.queryForList("select object_key from files where owner_id in (?,?)", String.class, owner, other)) {
            storage.delete(UUID.fromString(key));
        }
        jdbc.update("delete from files where owner_id in (?,?)", owner, other);
        jdbc.update("delete from users where id in (?,?)", owner, other);
    }

    private HttpResponse<byte[]> request(String method, String path, String bearer) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/files" + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (bearer != null) builder.header("Authorization", "Bearer " + bearer);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private UUID upload(String name, byte[] bytes, String bearer) throws Exception {
        var response = post(name, "text/plain", bytes, bearer);
        assertEquals(201, response.statusCode(), response.body());
        return UUID.fromString(json.readTree(response.body()).get("id").asString());
    }

    private void assertList(String bearer, UUID... ids) throws Exception {
        var response = request("GET", "", bearer);
        assertEquals(200, response.statusCode());
        var items = json.readTree(response.body()).get("items");
        assertTrue(items.isArray());
        assertEquals(ids.length, items.size());
        for (int i = 0; i < ids.length; i++) {
            assertEquals(ids[i].toString(), items.get(i).get("id").asString());
            assertEquals("AVAILABLE", items.get(i).get("state").asString());
        }
    }

    @Test
    void requiresAuthenticationAndHidesMissingFiles() throws Exception {
        String path = "/" + UUID.randomUUID();
        assertEquals(401, request("GET", "", null).statusCode());
        assertEquals(401, request("GET", path, null).statusCode());
        assertEquals(401, request("GET", path + "/content", null).statusCode());
        assertEquals(401, request("DELETE", path, null).statusCode());
        assertList(token);
        assertHidden(path, token);
    }

    private void assertHidden(String path, String bearer) throws Exception {
        for (var response : java.util.List.of(request("GET", path, bearer),
                request("GET", path + "/content", bearer), request("DELETE", path, bearer))) {
            assertEquals(404, response.statusCode());
            assertEquals("FILE_NOT_FOUND", json.readTree(response.body()).get("code").asString());
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void isolatesOwnersAndDeletesOriginal() throws Exception {
        String second = createUser(other);
        byte[] bytes = "original\r\nстрока 2\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        UUID first = upload("notes.txt", bytes, token);
        assertList(second);
        UUID secondFile = upload("notes.txt", "other".getBytes(), second);
        UUID id = upload("report; v2.txt", bytes, token);
        String path = "/" + id;
        assertList(token, id, first);
        assertList(second, secondFile);
        assertHidden(path, second);
        assertHidden("/" + secondFile, token);
        var metadata = request("GET", path, token);
        assertEquals(200, metadata.statusCode());
        assertEquals("report; v2.txt", json.readTree(metadata.body()).get("name").asString());
        var download = request("GET", path + "/content", token);
        assertEquals(200, download.statusCode());
        assertArrayEquals(bytes, download.body());
        assertEquals("text/plain", download.headers().firstValue("Content-Type").orElseThrow());
        var disposition = ContentDisposition.parse(download.headers().firstValue("Content-Disposition").orElseThrow());
        assertTrue(disposition.isAttachment());
        assertEquals("report_ v2.txt", disposition.getFilename());
        var key = UUID.fromString(files.findByIdAndOwnerId(id, owner).orElseThrow().getObjectKey());
        assertEquals(204, request("DELETE", path, token).statusCode());
        assertTrue(files.findByIdAndOwnerId(id, owner).isEmpty());
        assertThrows(StorageObjectNotFoundException.class, () -> storage.get(key, OutputStream.nullOutputStream()));
        assertHidden(path, token);
        assertList(token, first);
        assertList(second, secondFile);
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void resumesDeletionAfterStorageAndDatabaseFailures() throws Exception {
        UUID id = upload("notes.txt", "data".getBytes(), token);
        var key = UUID.fromString(files.findByIdAndOwnerId(id, owner).orElseThrow().getObjectKey());
        doThrow(new StorageUnavailableException(new java.io.IOException())).doCallRealMethod().when(storage).delete(key);
        String path = "/" + id;
        assertEquals(503, request("DELETE", path, token).statusCode());
        assertEquals("DELETING", files.findByIdAndOwnerId(id, owner).orElseThrow().getStorageStatus());
        assertList(token);
        assertEquals(404, request("GET", path + "/content", token).statusCode());
        assertHidden(path, createUser(other));
        storage.get(key, OutputStream.nullOutputStream());
        doThrow(new DataAccessResourceFailureException("test")).when(files).finishDeletion(id, owner);
        assertEquals(503, request("DELETE", path, token).statusCode());
        org.mockito.Mockito.reset(files);
        assertThrows(StorageObjectNotFoundException.class, () -> storage.get(key, OutputStream.nullOutputStream()));
        assertEquals(204, request("DELETE", path, token).statusCode());
        assertNoRows();
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void onlyOneConcurrentDeleteFinalizesTheFile() throws Exception {
        UUID id = upload("notes.txt", "data".getBytes(), token);
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/files/" + id))
                .header("Authorization", "Bearer " + token).DELETE().build();
        var first = client.sendAsync(request, HttpResponse.BodyHandlers.discarding());
        var second = client.sendAsync(request, HttpResponse.BodyHandlers.discarding());
        int[] statuses = {first.get().statusCode(), second.get().statusCode()};
        Arrays.sort(statuses);
        assertArrayEquals(new int[]{204, 404}, statuses);
        assertNoRows();
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        byte[] text = "sample".getBytes();
        assertEquals(401, post("file.txt", "text/plain", text, null).statusCode());
        assertEquals(400, post("file.txt", "text/plain", new byte[0], token).statusCode());
        assertEquals(400, post("../file.txt", "text/plain", text, token).statusCode());
        assertEquals(415, post("file.png", "image/png", text, token).statusCode());
        assertEquals(415, post("file.txt", "image/jpeg", text, token).statusCode());
        assertEquals(415, post("file.exe", "application/octet-stream", text, token).statusCode());
        var oversized = post("file.txt", "text/plain", new byte[25 * 1024 * 1024 + 1], token);
        assertEquals(413, oversized.statusCode());
        assertEquals("FILE_TOO_LARGE", json.readTree(oversized.body()).get("code").asString());
        assertNoRows();
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void preservesBinaryFiles() throws Exception {
        var image = new BufferedImage(3, 4, BufferedImage.TYPE_INT_RGB);
        for (String format : java.util.List.of("png", "jpeg")) {
            var bytes = new ByteArrayOutputStream();
            assertTrue(ImageIO.write(image, format, bytes));
            verifyBinary("photo." + format, "image/" + format, bytes.toByteArray());
        }
        verifyBinary("sample.pdf", "application/pdf", "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes());
    }

    private void verifyBinary(String name, String type, byte[] bytes) throws Exception {
        var response = post(name, type, bytes, token);
        assertEquals(201, response.statusCode(), response.body());
        var id = UUID.fromString(json.readTree(response.body()).get("id").asString());
        var file = files.findByIdAndOwnerId(id, owner).orElseThrow();
        assertEquals(type, file.getMimeType());
        var output = new ByteArrayOutputStream();
        storage.get(UUID.fromString(file.getObjectKey()), output);
        assertArrayEquals(bytes, output.toByteArray());
        var download = request("GET", "/" + id + "/content", token);
        assertEquals(200, download.statusCode());
        assertEquals(type, download.headers().firstValue("Content-Type").orElseThrow());
        assertArrayEquals(bytes, download.body());
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void uploadsAtLimit() throws Exception {
        byte[] bytes = new byte[25 * 1024 * 1024];
        Arrays.fill(bytes, (byte) 'x');
        var response = post("notes.txt", "text/plain", bytes, token);
        assertEquals(201, response.statusCode(), response.body());
        var dto = json.readTree(response.body());
        assertEquals(6, dto.size());
        var id = UUID.fromString(dto.get("id").asString());
        assertEquals("/api/files/" + id, response.headers().firstValue("Location").orElseThrow());
        var file = files.findByIdAndOwnerId(id, owner).orElseThrow();
        assertEquals("AVAILABLE", file.getStorageStatus());
        assertEquals("AVAILABLE", dto.get("state").asString());
        assertEquals("notes.txt", file.getName());
        assertEquals(file.getName(), dto.get("name").asString());
        assertEquals("text/plain", file.getMimeType());
        assertEquals(file.getMimeType(), dto.get("mediaType").asString());
        assertEquals(bytes.length, file.getSizeBytes().longValue());
        assertEquals(bytes.length, dto.get("sizeBytes").asLong());
        assertNotNull(Instant.parse(dto.get("createdAt").asString()));
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)), file.getChecksum());
        var output = new ByteArrayOutputStream(bytes.length);
        storage.get(UUID.fromString(file.getObjectKey()), output);
        assertArrayEquals(bytes, output.toByteArray());
    }

    @Test
    @EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
    void compensatesWhenPublishingFails() throws Exception {
        var key = new AtomicReference<UUID>();
        doAnswer(call -> {
            var file = files.findByIdAndOwnerId(call.getArgument(0), owner).orElseThrow();
            var objectKey = UUID.fromString(file.getObjectKey());
            storage.get(objectKey, OutputStream.nullOutputStream());
            key.set(objectKey);
            throw new DataAccessResourceFailureException("private database details");
        }).when(files).finishUpload(any(), eq("AVAILABLE"));

        var response = post("notes.txt", "text/plain", "sample".getBytes(), token);
        assertEquals(503, response.statusCode(), response.body());
        assertFalse(response.body().contains("private database details"));
        assertEquals("DEPENDENCY_UNAVAILABLE", json.readTree(response.body()).get("code").asString());
        assertNotNull(key.get());
        assertThrows(StorageObjectNotFoundException.class, () -> storage.get(key.get(), OutputStream.nullOutputStream()));
        assertNoRows();
    }

    private void assertNoRows() {
        assertEquals(0, jdbc.queryForObject("select count(*) from files where owner_id=?", Integer.class, owner));
    }

    private HttpResponse<String> post(String name, String type, byte[] bytes, String bearer) throws Exception {
        String header = "--dp9\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                + "\"\r\nContent-Type: " + type + "\r\n\r\n";
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/files"))
                .header("Content-Type", "multipart/form-data; boundary=dp9")
                .POST(HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(header),
                        HttpRequest.BodyPublishers.ofByteArray(bytes),
                        HttpRequest.BodyPublishers.ofString("\r\n--dp9--\r\n")));
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
