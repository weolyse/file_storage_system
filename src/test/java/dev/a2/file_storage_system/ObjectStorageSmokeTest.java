package dev.a2.file_storage_system;

import dev.a2.file_storage_system.config.StorageConfiguration;
import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import dev.a2.file_storage_system.service.ObjectStorageService;
import io.minio.MinioClient;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@EnabledIfSystemProperty(named = "storage.smoke", matches = "true")
@SpringBootTest(classes = {StorageConfiguration.class, ObjectStorageService.class},
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ObjectStorageSmokeTest {
    @Autowired ObjectStorageService storage;
    @Value("${app.storage.endpoint}") URI endpoint;
    @Value("${app.storage.bucket}") String bucket;

    @Test
    void putsReadsAndDeletesAPrivateObject() throws Exception {
        byte[] payload = new byte[64 * 1024];
        new Random(8).nextBytes(payload);
        var key = storage.newObjectKey();

        try {
            storage.put(key, new ByteArrayInputStream(payload), payload.length);
            var downloaded = new ByteArrayOutputStream();
            storage.get(key, downloaded);
            assertArrayEquals(payload, downloaded.toByteArray());

            var request = HttpRequest.newBuilder(endpoint.resolve("/" + bucket + "/" + key))
                    .timeout(Duration.ofSeconds(5)).GET().build();
            try (var http = HttpClient.newHttpClient()) {
                assertEquals(403, http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
            }
        } finally {
            storage.delete(key);
        }

        assertThrows(StorageObjectNotFoundException.class,
                () -> storage.get(key, new ByteArrayOutputStream()));
        storage.delete(key);
    }

    @Test
    void translatesAnUnreachableEndpoint() throws Exception {
        try (var socket = new Socket()) {
            // Reserve a loopback port without listening on it.
            socket.bind(new InetSocketAddress("127.0.0.1", 0));
            try (var client = MinioClient.builder()
                    .endpoint("http://127.0.0.1:" + socket.getLocalPort())
                    .region("us-east-1").credentials("smoke-test", "smoke-test").build()) {
                client.setTimeout(500, 500, 500);
                var offlineStorage = new ObjectStorageService(client, bucket);
                var key = offlineStorage.newObjectKey();
                assertThrows(StorageUnavailableException.class,
                        () -> offlineStorage.put(key, new ByteArrayInputStream(new byte[]{8}), 1));
                assertThrows(StorageUnavailableException.class,
                        () -> offlineStorage.get(key, new ByteArrayOutputStream()));
                assertThrows(StorageUnavailableException.class, () -> offlineStorage.delete(key));
            }
        }
    }
}
