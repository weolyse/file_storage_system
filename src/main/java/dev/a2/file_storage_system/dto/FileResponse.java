package dev.a2.file_storage_system.dto;

import java.time.Instant;
import java.util.UUID;

public record FileResponse(UUID id, String name, long sizeBytes, String mediaType,
                           String state, Instant createdAt) {}
