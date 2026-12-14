package com.example.ready2gobackend.model;

import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Builder
@Entity
@Table(name = "student_document")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Storage key (see FileStorageService), not a public URL. Download via GET /api/student-documents/{id}/file
    @Column(name = "file_path", nullable = false)
    private String filePath;

    // As sent by the client, only for display and the download name
    @Column(name = "original_filename")
    private String originalFilename;

    // Detected from the file content, not taken from the client
    @Column(name = "content_type")
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StudentDocStatus status = StudentDocStatus.PENDING;

    @Column(name = "submitted_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

}
