package dev.a2.file_storage_system.controller;

import dev.a2.file_storage_system.dto.FileResponse;
import dev.a2.file_storage_system.service.FileUploadService;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileUploadService uploads;

    @PostMapping(path = "/api/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(@AuthenticationPrincipal Jwt jwt,
                                               @RequestPart("file") MultipartFile file) {
        var result = uploads.upload(UUID.fromString(jwt.getSubject()), file);
        return ResponseEntity.created(URI.create("/api/files/" + result.id())).body(result);
    }
}
