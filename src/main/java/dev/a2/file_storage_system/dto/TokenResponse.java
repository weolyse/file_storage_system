package dev.a2.file_storage_system.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public final class TokenResponse {
    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;

    @Override public String toString() { return "TokenResponse[redacted]"; }
}
