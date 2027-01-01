package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Stores binary content. Callers resolve authorized file metadata before reading or deleting objects. */
@Service
public class ObjectStorageService {
    private final MinioClient client;
    private final String bucket;

    public ObjectStorageService(MinioClient client, @Value("${app.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    /** Allocates a key that can be recorded before upload and reused if the upload is retried. */
    public UUID newObjectKey() {
        return UUID.randomUUID();
    }

    /** Uploads exactly the given size in bytes and closes the source on success or failure. */
    public void put(UUID objectKey, InputStream source, long size) {
        try (source) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket).object(objectKey.toString())
                    .stream(source, size, -1)
                    .contentType("application/octet-stream")
                    .build());
        } catch (MinioException | GeneralSecurityException | IOException exception) {
            throw new StorageUnavailableException(exception);
        }
    }

    /**
     * Transfers bytes to the caller's destination and closes the S3 response.
     * If the transfer fails, the destination may already hold partial content.
     */
    public void get(UUID objectKey, OutputStream destination) {
        try (var response = open(objectKey)) {
            response.transferTo(destination);
        } catch (IOException exception) {
            throw new StorageUnavailableException(exception);
        }
    }

    /** The caller must close the response after streaming. */
    InputStream open(UUID objectKey) {
        var args = GetObjectArgs.builder().bucket(bucket).object(objectKey.toString()).build();
        try {
            return client.getObject(args);
        } catch (MinioException | GeneralSecurityException | IOException exception) {
            if (exception instanceof ErrorResponseException error
                    && "NoSuchKey".equals(error.errorResponse().code())) {
                throw new StorageObjectNotFoundException(exception);
            }
            throw new StorageUnavailableException(exception);
        }
    }

    /** Deletes the object. Repeating a successful delete is safe. */
    public void delete(UUID objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket).object(objectKey.toString()).build());
        } catch (MinioException | GeneralSecurityException | IOException exception) {
            throw new StorageUnavailableException(exception);
        }
    }
}
