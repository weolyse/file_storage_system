package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.dto.FileResponse;
import dev.a2.file_storage_system.model.entity.StoredFile;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import dev.a2.file_storage_system.repository.StoredFileRepository;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class FileUploadService {
    private final StoredFileRepository files;
    private final ObjectStorageService storage;
    private final String bucket;

    public FileUploadService(StoredFileRepository files, ObjectStorageService storage,
                             @Value("${app.storage.bucket}") String bucket) {
        this.files = files;
        this.storage = storage;
        this.bucket = bucket;
    }

    // Each repository write commits independently of the object transfer.
    public FileResponse upload(UUID ownerId, MultipartFile upload) {
        var key = storage.newObjectKey();
        var file = new StoredFile();
        try {
            var metadata = UploadValidator.validate(upload);
            file.setOwnerId(ownerId);
            file.setBucket(bucket);
            file.setObjectKey(key.toString());
            file.setName(metadata.name());
            file.setSizeBytes(upload.getSize());
            file.setMimeType(metadata.mediaType());
            file.setChecksum(metadata.checksum());
            file.setStorageStatus("UPLOADING");
            files.save(file);

            storage.put(key, upload.getInputStream(), upload.getSize());
            if (files.finishUpload(file.getId(), "AVAILABLE") != 1) {
                throw new IllegalStateException("Upload intent no longer active");
            }
        } catch (IOException | DataAccessException | TransactionException | StorageUnavailableException
                 | IllegalStateException failure) {
            if (file.getId() != null) compensate(file.getId(), ownerId, key);
            throw new StorageUnavailableException(failure);
        }
        return new FileResponse(file.getId(), file.getName(), file.getSizeBytes(),
                file.getMimeType(), "AVAILABLE", file.getCreatedAt());
    }

    private void compensate(UUID id, UUID ownerId, UUID key) {
        try {
            // A lost commit acknowledgement may mean the file is already AVAILABLE.
            if (files.finishUpload(id, "DELETING") == 1) {
                storage.delete(key);
                files.finishDeletion(id, ownerId);
            }
        } catch (RuntimeException cleanupFailure) {
            log.warn("Upload {} needs reconciliation ({})", id, cleanupFailure.getClass().getSimpleName());
        }
    }
}
