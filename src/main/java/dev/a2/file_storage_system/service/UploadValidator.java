package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.model.exceptions.InvalidUploadException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

final class UploadValidator {
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final Pattern UNSAFE = Pattern.compile("[\\p{Cc}/\\\\]");
    private static final Map<String, String> TYPES = Map.of(
            "txt", "text/plain", "pdf", "application/pdf",
            "jpg", "image/jpeg", "jpeg", "image/jpeg", "png", "image/png");

    record Metadata(String name, String mediaType, String checksum) {}

    static Metadata validate(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new InvalidUploadException(BAD_REQUEST, "EMPTY_FILE", "File must not be empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new MaxUploadSizeExceededException(MAX_BYTES);
        }
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank() || !name.equals(name.strip())
                || name.codePointCount(0, name.length()) > 255 || UNSAFE.matcher(name).find()
                || name.equals(".") || name.equals("..")) {
            throw new InvalidUploadException(BAD_REQUEST, "INVALID_FILENAME", "Invalid file name.");
        }
        int dot = name.lastIndexOf('.');
        String type = dot > 0 ? TYPES.get(name.substring(dot + 1).toLowerCase(Locale.ROOT)) : null;
        String declared = file.getContentType();
        if (type == null || declared == null || !type.equalsIgnoreCase(declared.split(";", 2)[0].strip())) {
            throw unsupported();
        }

        var digest = sha256();
        try (var input = new BufferedInputStream(new DigestInputStream(file.getInputStream(), digest))) {
            input.mark(32);
            byte[] header = input.readNBytes(16);
            input.reset();
            String prefix = new String(header, StandardCharsets.ISO_8859_1);
            if (type.equals("text/plain")) {
                if (prefix.startsWith("%PDF-") || !isText(input)) throw unsupported();
            } else {
                checkBinary(input, file.getSize(), type, header);
            }
        }
        return new Metadata(name, type, HexFormat.of().formatHex(digest.digest()));
    }

    private static void checkBinary(InputStream input, long size, String type, byte[] header) throws IOException {
        // Read through the digest stream, including the bytes between the format markers.
        byte[] buffer = new byte[8192];
        long remaining = size;
        while (remaining > 1024) {
            int count = input.read(buffer, 0, (int) Math.min(buffer.length, remaining - 1024));
            if (count < 0) throw unsupported();
            remaining -= count;
        }
        byte[] tail = input.readNBytes((int) remaining);
        String signature = HexFormat.of().formatHex(header);
        boolean matches = switch (type) {
            case "image/png" -> signature.equals("89504e470d0a1a0a0000000d49484452")
                    && HexFormat.of().formatHex(tail).endsWith("0000000049454e44ae426082");
            case "image/jpeg" -> signature.startsWith("ffd8ff") && HexFormat.of().formatHex(tail).endsWith("ffd9");
            case "application/pdf" -> new String(header, StandardCharsets.ISO_8859_1).startsWith("%PDF-")
                    && new String(tail, StandardCharsets.ISO_8859_1).stripTrailing().endsWith("%%EOF");
            default -> false;
        };
        if (!matches) throw unsupported();
    }

    private static boolean isText(InputStream input) throws IOException {
        var reader = new InputStreamReader(input, StandardCharsets.UTF_8.newDecoder());
        char[] buffer = new char[8192];
        try {
            for (int count; (count = reader.read(buffer)) != -1;) {
                for (int i = 0; i < count; i++) {
                    char c = buffer[i];
                    if (Character.isISOControl(c) && !Character.isWhitespace(c)) return false;
                }
            }
            return true;
        } catch (CharacterCodingException invalidEncoding) {
            return false;
        }
    }

    private static InvalidUploadException unsupported() {
        return new InvalidUploadException(UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                "Use PDF, UTF-8 TXT, PNG or JPEG with matching name, content and media type.");
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
