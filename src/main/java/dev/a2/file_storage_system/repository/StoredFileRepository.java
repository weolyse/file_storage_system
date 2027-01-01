package dev.a2.file_storage_system.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import dev.a2.file_storage_system.model.entity.StoredFile;

public interface StoredFileRepository extends Repository<StoredFile, UUID> {
    Optional<StoredFile> findByIdAndOwnerId(UUID id, UUID ownerId);

    StoredFile save(StoredFile file);

    @Transactional
    @Modifying
    @Query("update StoredFile f set f.storageStatus = :status where f.id = :id and f.storageStatus = 'UPLOADING'")
    int finishUpload(UUID id, String status);

    @Transactional
    @Modifying
    @Query("delete from StoredFile f where f.id = :id and f.storageStatus = 'DELETING'")
    void removeFailedUpload(UUID id);
}
