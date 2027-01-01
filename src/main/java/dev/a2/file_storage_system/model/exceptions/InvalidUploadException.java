package dev.a2.file_storage_system.model.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class InvalidUploadException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public InvalidUploadException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
