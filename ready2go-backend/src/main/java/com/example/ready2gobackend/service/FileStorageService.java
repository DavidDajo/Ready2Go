package com.example.ready2gobackend.service;

import org.springframework.core.io.Resource;

// Stores uploaded files outside the database. Callers keep only the returned key.
// The local disk implementation can later be swapped for S3 or similar without touching the callers.
public interface FileStorageService {

    // Saves the bytes under a new random name inside the folder and returns its key,
    // e.g. "student-documents/2026/12/3f2a...e1.pdf". The client's file name is never used as a path.
    String store(byte[] content, String folder, String extension);

    // Throws ResourceNotFoundException when the key does not exist
    Resource load(String key);

    // Does nothing when the file is already gone
    void delete(String key);
}
