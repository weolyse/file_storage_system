package dev.a2.file_storage_system.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Getter
@NoArgsConstructor
public final class LoginRequest {
    @NotBlank(message = "Email is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 254, message = "Email must be at most 254 characters.")
    @Pattern(regexp = "[\\x21-\\x7E]+", message = "Email must use ASCII characters without spaces.")
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Setter
    @NotBlank(message = "Password is required.")
    @Size(max = 72, message = "Password must be at most 72 characters.")
    private String password;

    public void setEmail(String email) {
        this.email = RegisterRequest.normalizeEmail(email);
    }

    @Override public String toString() { return "LoginRequest[redacted]"; }
}
