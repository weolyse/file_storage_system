package dev.a2.file_storage_system.controller;

import dev.a2.file_storage_system.dto.FileResponse;
import dev.a2.file_storage_system.service.FileService;
import dev.a2.file_storage_system.service.FileUploadService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileUploadService uploads;
    private final FileService files;

    public record FileList(List<FileResponse> items) {}

    @GetMapping("/api/files")
    public FileList list(@AuthenticationPrincipal Jwt jwt) {
        return new FileList(files.list(UUID.fromString(jwt.getSubject())));
    }

    @GetMapping("/api/files/{id}")
    public FileResponse metadata(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return files.metadata(UUID.fromString(jwt.getSubject()), id);
    }

    @GetMapping("/api/files/{id}/content")
    public void download(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                         HttpServletResponse response) throws IOException {
        var download = files.download(UUID.fromString(jwt.getSubject()), id);
        try (var input = download.content()) {
            var file = download.metadata();
            String name = file.name().replaceAll("[^\\p{L}\\p{N}\\p{M} ._()-]", "_");
            var disposition = ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build();
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
            response.setContentType(file.mediaType());
            response.setContentLengthLong(file.sizeBytes());
            input.transferTo(response.getOutputStream());
        }
    }

    @DeleteMapping("/api/files/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        files.delete(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/api/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(@AuthenticationPrincipal Jwt jwt,
                                               @RequestPart("file") MultipartFile file) {
        var result = uploads.upload(UUID.fromString(jwt.getSubject()), file);
        return ResponseEntity.created(URI.create("/api/files/" + result.id())).body(result);
    }
}
