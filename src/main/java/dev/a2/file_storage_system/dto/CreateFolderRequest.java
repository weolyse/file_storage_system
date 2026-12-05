package dev.a2.file_storage_system.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Future folder endpoint input; identity always comes from authentication. */
@Getter
@NoArgsConstructor
public final class CreateFolderRequest {
    @Setter
    private UUID parentId;

    @Setter
    @NotBlank(message = "Folder name is required.")
    @Size(max = 255, message = "Folder name must be at most 255 characters.")
    @Pattern(regexp = "(?!\\.{1,2}$)[^\\p{Cntrl}/\\\\]+",
            message = "Folder name cannot contain slashes or control characters or be '.' or '..'.")
    private String name;
}
