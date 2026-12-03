package dev.a2.file_storage_system.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import dev.a2.file_storage_system.model.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {
}
