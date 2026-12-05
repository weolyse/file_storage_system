package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.dto.StatusResponse;
import dev.a2.file_storage_system.repository.DatabaseStatusRepository;
import org.springframework.stereotype.Service;

@Service
public class StatusService {

    private final DatabaseStatusRepository repository;
    public StatusService(DatabaseStatusRepository repository) { this.repository = repository; }

    public StatusResponse status() {
        repository.isAvailable();
        return new StatusResponse("UP");
    }
}
