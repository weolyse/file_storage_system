package dev.a2.file_storage_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Future folder endpoint input; identity always comes from authentication. */
public record CreateFolderRequest(UUID parentId,
    @NotBlank @Size(max = 255)
    @Pattern(regexp = "(?!\\.{1,2}$)[^\\p{Cntrl}/\\\\]+") String name) {}
