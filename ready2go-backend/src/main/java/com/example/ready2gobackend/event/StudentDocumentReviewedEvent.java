package com.example.ready2gobackend.event;

import com.example.ready2gobackend.model.enumerations.StudentDocStatus;

import java.time.LocalDate;

// Published when an admin approves or rejects a student document -> a listener will email the student.
// validUntil is set for APPROVED, rejectionReason for REJECTED.
public record StudentDocumentReviewedEvent(Long documentId, Long userId, StudentDocStatus status,
                                           LocalDate validUntil, String rejectionReason) {
}
