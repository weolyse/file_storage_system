package dev.a2.file_storage_system.model.exceptions;

public class StorageUnavailableException extends RuntimeException {
    public StorageUnavailableException(Throwable cause) {
        super("Object storage unavailable.", cause);
    }
}
