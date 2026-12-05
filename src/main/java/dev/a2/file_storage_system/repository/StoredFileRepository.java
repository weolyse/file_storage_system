package dev.a2.file_storage_system.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;
import dev.a2.file_storage_system.model.entity.StoredFile;

public interface StoredFileRepository extends Repository<StoredFile, UUID> {
    Optional<StoredFile> findByIdAndOwnerId(UUID id, UUID ownerId);
}
