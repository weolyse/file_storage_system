package dev.a2.file_storage_system.storage;

import java.io.InputStream;
import java.io.OutputStream;

public interface ObjectStorage {
    String put(InputStream content, long sizeBytes, String contentType);

    void get(String objectKey, OutputStream destination);

    void delete(String objectKey);
}
