package dev.a2.file_storage_system.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public final class UserResponse {
    private final UUID id;
    private final String email;
    private final String name;
    private final String role;
    private final Instant createdAt;
}
