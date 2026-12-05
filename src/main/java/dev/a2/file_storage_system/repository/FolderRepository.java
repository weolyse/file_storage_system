package dev.a2.file_storage_system.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;
import dev.a2.file_storage_system.model.entity.Folder;

public interface FolderRepository extends Repository<Folder, UUID> {
    Optional<Folder> findByIdAndOwnerId(UUID id, UUID ownerId);
}
