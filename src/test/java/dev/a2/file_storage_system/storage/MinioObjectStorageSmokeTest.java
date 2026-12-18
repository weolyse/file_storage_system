package dev.a2.file_storage_system.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "MINIO_SMOKE_TEST", matches = "true")
class MinioObjectStorageSmokeTest {
    @Autowired
    private ObjectStorage storage;

    @Test
    void closesUploadStreamWhenInputIsInvalid() {
        var source = new TrackedInputStream(new byte[] {1});

        assertThrows(IllegalArgumentException.class,
                () -> storage.put(source, 0, "application/octet-stream"));

        assertTrue(source.isClosed());
    }

    @Test
    void storesRetrievesAndDeletesAnObjectByteForByte() throws IOException {
        byte[] content = new byte[16_384];
        new Random(42).nextBytes(content);
        var source = new TrackedInputStream(content);
        String objectKey = null;
        String deletedObjectKey;

        try {
            objectKey = storage.put(source, content.length, "application/octet-stream");
            assertTrue(source.isClosed());
            assertFalse(objectKey.contains("/"));

            var downloaded = new ByteArrayOutputStream();
            storage.get(objectKey, downloaded);
            assertArrayEquals(content, downloaded.toByteArray());

            storage.delete(objectKey);
            deletedObjectKey = objectKey;
            objectKey = null;
        } finally {
            if (objectKey != null) {
                storage.delete(objectKey);
            }
        }

        assertThrows(ObjectNotFoundException.class,
                () -> storage.get(deletedObjectKey, new ByteArrayOutputStream()));
    }

    private static final class TrackedInputStream extends ByteArrayInputStream {
        private boolean closed;

        private TrackedInputStream(byte[] content) {
            super(content);
        }

        @Override
        public void close() {
            closed = true;
        }

        boolean isClosed() {
            return closed;
        }
    }
}
