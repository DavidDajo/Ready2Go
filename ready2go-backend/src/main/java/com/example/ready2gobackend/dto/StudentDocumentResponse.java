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
    private String fileUrl;
    private StudentDocStatus status;
    private LocalDateTime submittedAt;
    private String reviewedByEmail;
    private LocalDateTime reviewedAt;
    private String rejectionReason;
}
