package dev.a2.file_storage_system.controller;

import dev.a2.file_storage_system.dto.StatusResponse;
import dev.a2.file_storage_system.service.StatusService;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {

    private final StatusService service;
    public StatusController(StatusService service) { this.service = service; }

    @GetMapping("/api/status")
    public ResponseEntity<StatusResponse> status() {
        try { return ResponseEntity.ok(service.status()); }
        catch (DataAccessException exception) {
            return ResponseEntity.status(503).body(new StatusResponse("DOWN"));
        }
    }
}
