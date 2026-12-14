package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.YearMonth;
import java.util.UUID;
import java.util.regex.Pattern;

// Files live under app.storage.dir (default ./uploads, relative to the working directory).
@Service
@Slf4j
public class LocalFileStorageService implements FileStorageService {

    private static final Pattern SAFE_SEGMENT = Pattern.compile("[a-z0-9-]+");

    private final Path root;

    public LocalFileStorageService(@Value("${app.storage.dir}") String storageDir) {
        this.root = Path.of(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the storage folder " + root, e);
        }
        log.info("File storage folder: {}", root);
    }

    @Override
    public String store(byte[] content, String folder, String extension) {
        if (!SAFE_SEGMENT.matcher(folder).matches() || !SAFE_SEGMENT.matcher(extension).matches()) {
            throw new IllegalArgumentException("Unsafe folder or extension: " + folder + ", " + extension);
        }
        YearMonth month = YearMonth.now();
        String key = "%s/%d/%02d/%s.%s".formatted(folder, month.getYear(), month.getMonthValue(),
                UUID.randomUUID(), extension);
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            // Write to a temp file first, so a crash never leaves a half-written document under the real name
            Path temp = Files.createTempFile(target.getParent(), "upload-", ".tmp");
            try {
                Files.write(temp, content);
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the file", e);
        }
        return key;
    }

    @Override
    public Resource load(String key) {
        Path path = resolve(key);
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("File not found");
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            log.warn("Could not delete stored file {}: {}", key, e.getMessage());
        }
    }

    // Keys come from our own database, but check anyway that they cannot point outside the root
    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root) || path.equals(root)) {
            throw new ResourceNotFoundException("File not found");
        }
        return path;
    }
}
