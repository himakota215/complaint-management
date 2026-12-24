package com.complaintmanagement.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

// Saves complaint attachments to disk and reads them back.
@Service
public class FileStorageService {
    public static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB

    // allowed extensions -> content type we send back on download
    private static final Map<String, String> TYPES = Map.of(
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "pdf", "application/pdf",
            "txt", "text/plain",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    public record Stored(String storedName, String originalName, String contentType) {}

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    /** True when the request really contains a file (browsers may send an empty part). */
    public boolean present(MultipartFile file) {
        return file != null && !(file.isEmpty() && (file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()));
    }

    public void validate(MultipartFile file) {
        if (file.isEmpty()) throw bad("The attached file is empty");
        if (file.getSize() > MAX_BYTES) throw bad("The attached file is too large (maximum 5 MB)");
        if (TYPES.get(extension(displayName(file))) == null) {
            throw bad("This file type is not allowed. Use PNG, JPG, PDF, TXT, DOC or DOCX");
        }
    }

    public Stored store(MultipartFile file) {
        validate(file);
        String original = displayName(file);
        String ext = extension(original);
        String stored = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(root);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, root.resolve(stored));
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the attached file");
        }
        return new Stored(stored, original, TYPES.get(ext));
    }

    public Resource load(String storedName) {
        Path p = root.resolve(storedName).normalize();
        if (!p.startsWith(root) || !Files.isRegularFile(p)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment file not found");
        }
        return new FileSystemResource(p);
    }

    // file name as shown to users: no folders, limited length
    private String displayName(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename();
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).trim();
        if (name.isEmpty()) name = "attachment";
        if (name.length() > 150) {
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            name = name.substring(0, 150 - ext.length()) + ext;
        }
        return name;
    }

    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
}