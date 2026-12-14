package com.pse.sob.materialrequest.material;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import com.pse.sob.materialrequest.common.BusinessException;

@Service
class MaterialImageService {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private final JdbcTemplate jdbc;
    private final Path directory;

    MaterialImageService(JdbcTemplate jdbc, @Value("${app.uploads.dir}") String uploadDirectory) {
        this.jdbc = jdbc;
        this.directory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    void replace(long materialId, MultipartFile upload) {
        if (upload.isEmpty() || upload.getSize() > MAX_BYTES) throw invalid("Image must be between 1 byte and 5 MB.");
        String original = upload.getOriginalFilename() == null ? "" : upload.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(original.endsWith(".jpg") || original.endsWith(".jpeg") || original.endsWith(".png") || original.endsWith(".webp")))
            throw invalid("Image must be JPG, PNG or WebP.");
        byte[] bytes;
        try {
            bytes = upload.getBytes();
        } catch (IOException e) {
            throw invalid("Image could not be read.");
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES) throw invalid("Image must be between 1 byte and 5 MB.");
        String extension = validate(bytes, original);
        String previous = imageName(materialId, false, true);
        String filename = UUID.randomUUID() + "." + extension;
        Path target = directory.resolve(filename);
        try {
            Files.createDirectories(directory);
            Path staging = Files.createTempFile(directory, "upload-", ".tmp");
            try {
                Files.write(staging, bytes);
                Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(staging);
            }
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_STORAGE_FAILED", "Image storage is unavailable.");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) deleteQuietly(previous);
                else deleteQuietly(filename);
            }
        });
        jdbc.update("UPDATE materials SET image_filename = ?, version = version + 1 WHERE id = ?", filename, materialId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    void remove(long materialId) {
        String previous = imageName(materialId, false, true);
        if (previous == null) return;
        jdbc.update("UPDATE materials SET image_filename = NULL, version = version + 1 WHERE id = ?", materialId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { deleteQuietly(previous); }
        });
    }

    ImageData read(long materialId, boolean activeOnly) {
        String filename = imageName(materialId, activeOnly, false);
        if (filename == null) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material image not found.");
        Path target = safePath(filename);
        try {
            byte[] bytes = Files.readAllBytes(target);
            String mediaType = filename.endsWith(".jpg") ? "image/jpeg" : filename.endsWith(".png") ? "image/png" : "image/webp";
            return new ImageData(bytes, mediaType);
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material image not found.");
        }
    }

    private String imageName(long materialId, boolean activeOnly, boolean lock) {
        var rows = jdbc.queryForList("SELECT image_filename FROM materials WHERE id = ? "
                + (activeOnly ? "AND active = TRUE " : "") + (lock ? "FOR UPDATE" : ""), materialId);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material not found.");
        return (String) rows.getFirst().get("image_filename");
    }

    private String validate(byte[] bytes, String original) {
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalid("Image content is not supported.");
            var reader = readers.next();
            try {
                reader.setInput(stream);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > 40_000_000)
                    throw invalid("Image dimensions are invalid or too large.");
                if (reader.read(0) == null) throw invalid("Image content could not be decoded.");
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                return switch (format) {
                    case "jpeg", "jpg" -> {
                        if (!original.endsWith(".jpg") && !original.endsWith(".jpeg")) throw invalid("Image extension does not match content.");
                        yield "jpg";
                    }
                    case "png" -> {
                        if (!original.endsWith(".png")) throw invalid("Image extension does not match content.");
                        yield "png";
                    }
                    case "webp" -> {
                        if (!original.endsWith(".webp")) throw invalid("Image extension does not match content.");
                        yield "webp";
                    }
                    default -> throw invalid("Image content is not supported.");
                };
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw invalid("Image content could not be decoded.");
        }
    }

    private Path safePath(String filename) {
        if (!filename.matches("[0-9a-fA-F-]{36}\\.(jpg|png|webp)"))
            throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material image not found.");
        Path target = directory.resolve(filename).normalize();
        if (!target.startsWith(directory) || Files.isSymbolicLink(target))
            throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Material image not found.");
        return target;
    }

    private void deleteQuietly(String filename) {
        if (filename == null) return;
        try { Files.deleteIfExists(safePath(filename)); } catch (IOException ignored) { }
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", message);
    }

    record ImageData(byte[] bytes, String mediaType) {}
}
