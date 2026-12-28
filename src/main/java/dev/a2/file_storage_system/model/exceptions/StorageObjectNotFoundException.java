package dev.a2.file_storage_system.model.exceptions;

public class StorageObjectNotFoundException extends RuntimeException {
    public StorageObjectNotFoundException(Throwable cause) {
        super("Stored object not found.", cause);
    }
}
