package com.civicpulse.service;

import com.civicpulse.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/** Local disk storage. Swap this class for an S3 implementation later. */
@Service
public class FileStorageService {
    private static final Map<String, String> ALLOWED = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");

    private final Path root;
    private final long maxBytes;

    public record StoredFile(String fileName, String url, String contentType, long size) {}

    public FileStorageService(@Value("${app.storage.upload-dir}") String uploadDir,
                              @Value("${app.storage.max-file-size-bytes}") long maxBytes) throws IOException {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        Files.createDirectories(root);
    }

    public StoredFile store(MultipartFile file, String subFolder) {
        validate(file);
        String ext = ALLOWED.get(file.getContentType());
        String name = UUID.randomUUID() + "." + ext;
        try {
            Path dir = root.resolve(subFolder).normalize();
            if (!dir.startsWith(root)) throw new BadRequestException("Invalid folder");
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not store file", e);
        }
        return new StoredFile(name, "/uploads/" + subFolder + "/" + name, file.getContentType(), file.getSize());
    }

    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("File is empty");
        if (file.getSize() > maxBytes) throw new BadRequestException("Each image must be 5 MB or smaller");
        String type = file.getContentType();
        if (type == null || !ALLOWED.containsKey(type)) {
            throw new BadRequestException("Only JPG, PNG or WEBP images are allowed");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] h = in.readNBytes(12);
            if (!matchesMagic(type, h)) throw new BadRequestException("File content does not match an image type");
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file");
        }
    }

    static boolean matchesMagic(String type, byte[] h) {
        if (h.length < 4) return false;
        return switch (type) {
            case "image/jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case "image/png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "image/webp" -> h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
