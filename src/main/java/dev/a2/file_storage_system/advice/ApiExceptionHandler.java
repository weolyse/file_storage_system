package dev.a2.file_storage_system.advice;

import dev.a2.file_storage_system.dto.ApiError;
import dev.a2.file_storage_system.model.exceptions.DuplicateEmailException;
import dev.a2.file_storage_system.model.exceptions.FileNotFoundException;
import dev.a2.file_storage_system.model.exceptions.InvalidPasswordException;
import dev.a2.file_storage_system.model.exceptions.InvalidUploadException;
import dev.a2.file_storage_system.model.exceptions.StorageObjectNotFoundException;
import dev.a2.file_storage_system.model.exceptions.StorageUnavailableException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(InvalidUploadException.class)
    ResponseEntity<ApiError> invalidUpload(InvalidUploadException exception) {
        return error(exception.getStatus(), exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ApiError> tooLarge() {
        return error(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE", "Maximum file size is 25 MiB.");
    }

    @ExceptionHandler({MultipartException.class, MissingServletRequestPartException.class})
    ResponseEntity<ApiError> invalidMultipart() {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Send a multipart file part named file.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMediaType() {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", "Unsupported request media type.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidFields(MethodArgumentNotValidException exception) {
        var fieldErrors = new LinkedHashMap<String, String>();
        for (var fieldError : exception.getBindingResult().getFieldErrors()) {
            String field = fieldError.getField();
            String message = fieldError.isBindingFailure() || fieldError.getDefaultMessage() == null
                    ? "Invalid value for this field." : fieldError.getDefaultMessage();
            if ("NotBlank".equals(fieldError.getCode())) {
                fieldErrors.put(field, message);
            } else {
                fieldErrors.putIfAbsent(field, message);
            }
        }
        return validationError(fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadableBody() {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "Send a valid JSON object with fields of the expected types.");
    }

    @ExceptionHandler(InvalidPasswordException.class)
    ResponseEntity<ApiError> invalidPassword() {
        return validationError(Map.of("password", "Password must not exceed 72 UTF-8 bytes."));
    }

    @ExceptionHandler(DuplicateEmailException.class)
    ResponseEntity<ApiError> duplicateEmail() {
        return error(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email is already registered.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ApiError> badCredentials() {
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials.");
    }

    @ExceptionHandler(FileNotFoundException.class)
    ResponseEntity<ApiError> fileNotFound() {
        return error(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "File not found.");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, AuthenticationServiceException.class})
    ResponseEntity<ApiError> unavailable() {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", "Database unavailable.");
    }

    @ExceptionHandler(StorageObjectNotFoundException.class)
    ResponseEntity<ApiError> storageObjectNotFound() {
        return error(HttpStatus.NOT_FOUND, "OBJECT_NOT_FOUND", "Stored object not found.");
    }

    @ExceptionHandler(StorageUnavailableException.class)
    ResponseEntity<ApiError> storageUnavailable() {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE", "Object storage unavailable.");
    }

    private static ResponseEntity<ApiError> validationError(Map<String, String> fields) {
        return ResponseEntity.badRequest().body(
                new ApiError("INVALID_REQUEST", "Correct the invalid fields and try again.", fields));
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message));
    }
}
