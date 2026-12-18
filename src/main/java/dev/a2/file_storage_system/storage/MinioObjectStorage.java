package dev.a2.file_storage_system.storage;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

public final class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final String bucket;

    public MinioObjectStorage(MinioClient client, String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public String put(InputStream content, long sizeBytes, String contentType) {
        if (content == null) {
            throw new IllegalArgumentException("Object content is required.");
        }

        try (content) {
            if (sizeBytes <= 0 || contentType == null || contentType.isBlank()) {
                throw new IllegalArgumentException("Object content, positive size and content type are required.");
            }

            String objectKey = UUID.randomUUID().toString();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(content, sizeBytes, -1L)
                    .contentType(contentType)
                    .build());
            return objectKey;
        } catch (ErrorResponseException exception) {
            throw unavailable(exception);
        } catch (MinioException | IOException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void get(String objectKey, OutputStream destination) {
        requireServerGeneratedKey(objectKey);
        if (destination == null) {
            throw new IllegalArgumentException("A destination stream is required.");
        }

        try (var object = client.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .build())) {
            object.transferTo(destination);
        } catch (ErrorResponseException exception) {
            if ("NoSuchKey".equals(exception.errorResponse().code())
                    || "NoSuchObject".equals(exception.errorResponse().code())) {
                throw new ObjectNotFoundException();
            }
            throw unavailable(exception);
        } catch (MinioException | IOException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void delete(String objectKey) {
        requireServerGeneratedKey(objectKey);
        try {
            client.removeObject(io.minio.RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .build());
        } catch (ErrorResponseException exception) {
            throw unavailable(exception);
        } catch (MinioException exception) {
            throw unavailable(exception);
        }
    }

    private static void requireServerGeneratedKey(String objectKey) {
        try {
            if (!UUID.fromString(objectKey).toString().equals(objectKey)) {
                throw new IllegalArgumentException("Invalid object key.");
            }
        } catch (NullPointerException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid object key.", exception);
        }
    }

    private static ObjectStorageUnavailableException unavailable(Exception cause) {
        return new ObjectStorageUnavailableException(cause);
    }
}
