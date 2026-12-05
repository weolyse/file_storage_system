package dev.a2.file_storage_system.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;
import dev.a2.file_storage_system.dto.ApiError;

final class SecurityErrors {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private SecurityErrors() {}

    static void unauthorized(HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        write(response, 401, new ApiError("UNAUTHORIZED", "A valid Bearer token is required."));
    }

    static void forbidden(HttpServletResponse response) throws IOException {
        write(response, 403, new ApiError("FORBIDDEN", "Access denied."));
    }

    private static void write(HttpServletResponse response, int status, ApiError error) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        JSON.writeValue(response.getOutputStream(), error);
    }
}
