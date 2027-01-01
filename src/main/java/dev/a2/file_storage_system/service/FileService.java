package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.dto.FileResponse;
import dev.a2.file_storage_system.model.entity.StoredFile;
import dev.a2.file_storage_system.model.exceptions.FileNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import dev.a2.file_storage_system.repository.StoredFileRepository;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FileService {
    private final StoredFileRepository files;
    private final ObjectStorageService storage;

    public List<FileResponse> list(UUID ownerId) {
        return files.listAvailable(ownerId).stream().map(FileService::response).toList();
    }

    public FileResponse metadata(UUID ownerId, UUID id) {
        return response(available(ownerId, id));
    }

    public record Download(FileResponse metadata, InputStream content) {}

    public Download download(UUID ownerId, UUID id) {
        var file = available(ownerId, id);
        try {
            return new Download(response(file), storage.open(UUID.fromString(file.getObjectKey())));
        } catch (StorageObjectNotFoundException missingObject) {
            throw new StorageUnavailableException(missingObject);
        }
    }

    public void delete(UUID ownerId, UUID id) {
        var file = files.findByIdAndOwnerId(id, ownerId).orElseThrow(FileNotFoundException::new);
        // Commit the tombstone before contacting MinIO. A retry can resume from DELETING.
        if ("AVAILABLE".equals(file.getStorageStatus())) {
            if (files.beginDeletion(id, ownerId) == 0) throw new FileNotFoundException();
        } else if (!"DELETING".equals(file.getStorageStatus())) {
            throw new FileNotFoundException();
        }
        storage.delete(UUID.fromString(file.getObjectKey()));
        if (files.finishDeletion(id, ownerId) == 0) throw new FileNotFoundException();
    }

    private StoredFile available(UUID ownerId, UUID id) {
        return files.findByIdAndOwnerId(id, ownerId)
                .filter(file -> "AVAILABLE".equals(file.getStorageStatus()))
                .orElseThrow(FileNotFoundException::new);
    }

    private static FileResponse response(StoredFile file) {
        return new FileResponse(file.getId(), file.getName(), file.getSizeBytes(),
                file.getMimeType(), file.getStorageStatus(), file.getCreatedAt());
    }
}
