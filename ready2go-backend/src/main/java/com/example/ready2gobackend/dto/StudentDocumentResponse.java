package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class StudentDocumentResponse {
    private Long id;
    private Long userId;
    private String userEmail;
    // API path that serves the file (owner or admin only)
    private String fileUrl;
    private String originalFilename;
    private String contentType;
    private Long fileSize;
    private StudentDocStatus status;
    private LocalDateTime submittedAt;
    private String reviewedByEmail;
    private LocalDateTime reviewedAt;
    private String rejectionReason;
}
