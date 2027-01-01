package dev.a2.file_storage_system;

import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
class FileUploadTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtEncoder encoder;
    @Autowired ObjectStorageService storage;
    @MockitoSpyBean StoredFileRepository files;
    @Value("${app.jwt.issuer}") String issuer;
    @Value("${app.jwt.audience}") String audience;
    private final UUID owner = UUID.randomUUID();
    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpClient client = HttpClient.newHttpClient();
    private String token;

    @BeforeEach
    void setup() {
        jdbc.update("insert into users(id,email,password_hash,name) values (?,?, 'test','Upload')",
                owner, owner + "@example.test");
        var claims = JwtClaimsSet.builder().subject(owner.toString()).issuer(issuer)
                .audience(java.util.List.of(audience)).expiresAt(Instant.now().plusSeconds(120)).build();
        token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @AfterEach
    void cleanup() {
        client.close();
        for (String key : jdbc.queryForList("select object_key from files where owner_id=?", String.class, owner)) {
            storage.delete(UUID.fromString(key));
        }
        jdbc.update("delete from files where owner_id=?", owner);
        jdbc.update("delete from users where id=?", owner);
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
