package dev.a2.file_storage_system.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import dev.a2.file_storage_system.model.entity.StoredFile;

public interface StoredFileRepository extends Repository<StoredFile, UUID> {
    Optional<StoredFile> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("""
            select f from StoredFile f where f.ownerId = :ownerId and f.storageStatus = 'AVAILABLE'
            order by f.createdAt desc, f.id desc
            """)
    List<StoredFile> listAvailable(UUID ownerId);

    @Transactional
    @Modifying
    @Query("""
            update StoredFile f set f.storageStatus = 'DELETING'
            where f.id = :id and f.ownerId = :ownerId and f.storageStatus = 'AVAILABLE'
            """)
    int beginDeletion(UUID id, UUID ownerId);

    StoredFile save(StoredFile file);

    @Transactional
    @Modifying
    @Query("update StoredFile f set f.storageStatus = :status where f.id = :id and f.storageStatus = 'UPLOADING'")
    int finishUpload(UUID id, String status);

    @Transactional
    @Modifying
    @Query("delete from StoredFile f where f.id = :id and f.ownerId = :ownerId and f.storageStatus = 'DELETING'")
    int finishDeletion(UUID id, UUID ownerId);
}
