package dev.a2.file_storage_system.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

@Getter
@NoArgsConstructor
public final class RegisterRequest {
    @NotBlank(message = "Email is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 254, message = "Email must be at most 254 characters.")
    @Pattern(regexp = "[\\x21-\\x7E]+", message = "Email must use ASCII characters without spaces.")
    private String email;

    @NotBlank(message = "Name is required.")
    @Size(max = 255, message = "Name must be at most 255 characters.")
    @Pattern(regexp = "[^\\p{Cntrl}]+", message = "Name cannot contain control characters.")
    private String name;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Setter
    @NotBlank(message = "Password is required.")
    @Size(min = 12, message = "Password must be at least 12 characters.")
    private String password;

    public void setEmail(String email) {
        this.email = normalizeEmail(email);
    }

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    @Override public String toString() { return "RegisterRequest[redacted]"; }
}
