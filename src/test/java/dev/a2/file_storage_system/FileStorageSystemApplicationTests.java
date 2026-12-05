package dev.a2.file_storage_system;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import dev.a2.file_storage_system.repository.FolderRepository;
import dev.a2.file_storage_system.repository.StoredFileRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.flywaydb.core.Flyway;
import dev.a2.file_storage_system.repository.UserRepository;
import dev.a2.file_storage_system.service.StatusService;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FileStorageSystemApplicationTests {
    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired StatusService status;

    @Autowired JwtEncoder jwtEncoder;
    @Autowired FolderRepository folders;
    @Autowired StoredFileRepository files;
    @LocalServerPort int port;

    @DynamicPropertySource
    static void testSecurity(DynamicPropertyRegistry properties) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        String secret = Base64.getEncoder().encodeToString(key);
        properties.add("app.jwt.secret", () -> secret);
        properties.add("app.jwt.issuer", () -> "integration-test");
        properties.add("app.jwt.audience", () -> "integration-api");
        properties.add("app.cors.allowed-origins", () -> "http://localhost:5173");
    }

    @Test
    void registrationLoginAndJwtValidation() throws Exception {
        var email = "dp7-" + UUID.randomUUID() + "@example.test";
        var credentials = """
                {"email":"%s","password":"correct-test-password"}
                """.formatted(email.toUpperCase(java.util.Locale.ROOT));
        var registration = """
                {"email":" %s ","password":"correct-test-password","name":"Test User","role":"ADMIN"}
                """.formatted(email.toUpperCase(java.util.Locale.ROOT));
        var json = JsonMapper.builder().build();

        try {
            var invalidRegistration = request("POST", "/register", """
                    {"email":"not-an-email","password":"short"}
                    """, null);
            assertEquals(400, invalidRegistration.statusCode());
            var errors = json.readTree(invalidRegistration.body()).get("fieldErrors");
            assertEquals("Enter a valid email address.", errors.get("email").asText());
            assertEquals("Name is required.", errors.get("name").asText());
            assertEquals("Password must be at least 12 characters.", errors.get("password").asText());
            assertFalse(invalidRegistration.body().contains("short"));
            assertEquals(401, request("GET", "/me", null, null).statusCode());
            var registered = request("POST", "/register", registration, null);
            assertEquals(201, registered.statusCode());
            var user = json.readTree(registered.body());
            String id = user.get("id").asText();
            assertEquals(email, user.get("email").asText());
            assertEquals("USER", user.get("role").asText());
            assertFalse(user.has("passwordHash"));
            assertTrue(users.findByEmail(email).orElseThrow().getPasswordHash().startsWith("$2a$"));
            assertEquals(409, request("POST", "/register", registration, null).statusCode());
            assertEquals(401, request("POST", "/login", credentials.replace("correct-test-password", "wrong"), null).statusCode());

            var login = request("POST", "/login", credentials, null);
            assertEquals(200, login.statusCode());
            var token = json.readTree(login.body());
            assertEquals(900, token.get("expiresIn").asInt());
            String accessToken = token.get("accessToken").asText();
            assertEquals(200, request("GET", "/me", null, accessToken).statusCode());
            assertEquals(id, json.readTree(request("GET", "/me", null, accessToken).body()).get("id").asText());

            var parts = accessToken.split("\\.");
            char replacement = parts[2].charAt(0) == 'A' ? 'B' : 'A';
            String tampered = parts[0] + "." + parts[1] + "." + replacement + parts[2].substring(1);
            Instant validUntil = Instant.now().plusSeconds(60);
            for (String invalid : List.of(tampered,
                    signedToken(id, "wrong-issuer", "integration-api", validUntil),
                    signedToken(id, "integration-test", "wrong-audience", validUntil),
                    signedToken(id, "integration-test", "integration-api", Instant.now().minusSeconds(1)))) {
                assertEquals(401, request("GET", "/me", null, invalid).statusCode());
            }
        } finally {
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    @Test
    void corsAllowsConfiguredFrontend() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            assertEquals("http://localhost:5173", preflight(client, "http://localhost:5173")
                    .headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
            assertEquals(403, preflight(client, "https://other.example.test").statusCode());
        }
    }

    private HttpResponse<Void> preflight(HttpClient client, String origin) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/me"))
                .header("Origin", origin).header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "Authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.discarding());
    }

    private String signedToken(String subject, String issuer, String audience, Instant expiry) {
        var claims = JwtClaimsSet.builder().subject(subject).issuer(issuer).audience(List.of(audience))
                .issuedAt(expiry.minusSeconds(900)).expiresAt(expiry).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private HttpResponse<String> request(String method, String route, String body, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth" + route));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test void contextLoadsAndMigrationsAreRepeatable() {
        flyway.validate();
        assertEquals(0, flyway.migrate().migrationsExecuted);
        assertEquals("UP", status.status().getStatus());
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name IN ('users','folders','files')", Integer.class));
    }

    @Test @Transactional void repositoriesMapRecordsAndHierarchyRejectsInvalidRelations() {
        jdbc.update("INSERT INTO users(id,email,password_hash,name) VALUES ('00000000-0000-0000-0000-000000000001','one@example.test','test-hash','One'), ('00000000-0000-0000-0000-000000000002','two@example.test','test-hash','Two')");
        assertEquals("One", users.findById(UUID.fromString("00000000-0000-0000-0000-000000000001")).orElseThrow().getName());
        jdbc.execute("""
            DO $$ BEGIN
            INSERT INTO folders(id,owner_id,name) VALUES ('10000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','root');
            INSERT INTO folders(id,owner_id,parent_id,name) VALUES ('10000000-0000-0000-0000-000000000002','00000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','child');
            BEGIN
                UPDATE folders SET parent_id='10000000-0000-0000-0000-000000000002' WHERE id='10000000-0000-0000-0000-000000000001';
                RAISE EXCEPTION 'cycle accepted';
            EXCEPTION WHEN check_violation THEN NULL; END;
            BEGIN
                INSERT INTO folders(id,owner_id,parent_id,name) VALUES ('10000000-0000-0000-0000-000000000003','00000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000001','foreign');
                RAISE EXCEPTION 'foreign parent accepted';
            EXCEPTION WHEN foreign_key_violation THEN NULL; END;
            INSERT INTO files(id,owner_id,folder_id,name,bucket,object_key,size_bytes,mime_type,checksum)
                VALUES ('20000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','file.txt','originals','server-key',1,'text/plain',repeat('a',64));
            BEGIN
                UPDATE files SET owner_id='00000000-0000-0000-0000-000000000002';
                RAISE EXCEPTION 'foreign folder accepted';
            EXCEPTION WHEN foreign_key_violation THEN NULL; END;
            END $$;
            """);
        UUID owner = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID other = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID folder = UUID.fromString("10000000-0000-0000-0000-000000000001");
        UUID file = UUID.fromString("20000000-0000-0000-0000-000000000001");
        assertTrue(folders.findByIdAndOwnerId(folder, owner).isPresent());
        assertTrue(folders.findByIdAndOwnerId(folder, other).isEmpty());
        assertTrue(files.findByIdAndOwnerId(file, owner).isPresent());
        assertTrue(files.findByIdAndOwnerId(file, other).isEmpty());
    }
}
