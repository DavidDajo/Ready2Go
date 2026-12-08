package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.StudentDocumentResponse;
import com.example.ready2gobackend.event.StudentDocumentReviewedEvent;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ForbiddenException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.StudentDocument;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.Role;
import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import com.example.ready2gobackend.repository.StudentDocumentRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.StudentDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentDocumentServiceImpl implements StudentDocumentService {

    // Student status is valid until 31 October. A student may upload the new document from 1 October
    // (the last month of validity), so the discount does not lapse while the admin reviews it.
    // An October upload already counts for the next academic year (see studentValidUntil).
    private static final int VALID_UNTIL_MONTH = 10;
    private static final int VALID_UNTIL_DAY = 31;

    private final StudentDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public StudentDocumentResponse submitDocument(Long userId, String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            throw new BadRequestException("A document file is required");
        }
        User user = findUser(userId);

        if (documentRepository.existsByUser_IdAndStatus(userId, StudentDocStatus.PENDING)) {
            throw new BadRequestException("You already have a document waiting for review");
        }

        if (isDiscountActive(user) && !inRenewalWindow(user.getStudentValidUntil(), LocalDate.now())) {
            throw new BadRequestException("Your student status is still valid until " + user.getStudentValidUntil()
                    + ". You can upload a new document from " + renewalOpensOn(user.getStudentValidUntil()));
        }

        //Uploading a document means the user is declaring themselves a student
        user.setStudent(true);
        userRepository.save(user);

        StudentDocument document = StudentDocument.builder()
                .user(user)
                .fileUrl(fileUrl)
                .status(StudentDocStatus.PENDING)
                .build();

        return toResponse(documentRepository.save(document));
    }

    @Override
    public List<StudentDocumentResponse> getUserDocuments(Long userId) {
        return documentRepository.findByUser_IdOrderBySubmittedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }


    @Override
    public StudentDocumentResponse getLatestDocument(Long userId) {
        return documentRepository.findFirstByUser_IdOrderBySubmittedAtDesc(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No student document found for user " + userId));
    }

    @Override
    public List<StudentDocumentResponse> getPendingDocuments() {
        return documentRepository.findByStatusOrderBySubmittedAtAsc(StudentDocStatus.PENDING)
                .stream()
                .map(this::toResponse).toList();
    }


    @Override
    @Transactional
    public StudentDocumentResponse approveDocument(Long documentId, Long adminId) {
        User admin = requireAdmin(adminId);
        StudentDocument document = findPending(documentId);

        document.setStatus(StudentDocStatus.APPROVED);
        document.setReviewedBy(admin);
        document.setReviewedAt(LocalDateTime.now());

        // Validity follows the UPLOAD date, not the review date
        LocalDate validUntil = studentValidUntil(document.getSubmittedAt().toLocalDate());

        User student = document.getUser();
        student.setStudent(true);
        // A renewal approved late must never shorten a validity the student already has
        if (student.getStudentValidUntil() == null || validUntil.isAfter(student.getStudentValidUntil())) {
            student.setStudentValidUntil(validUntil);
        }
        userRepository.save(student);

        StudentDocument saved = documentRepository.save(document);
        eventPublisher.publishEvent(new StudentDocumentReviewedEvent(
                saved.getId(), student.getId(), StudentDocStatus.APPROVED, student.getStudentValidUntil(), null));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public StudentDocumentResponse rejectDocument(Long documentId, Long adminId, String reason) {
        User admin = requireAdmin(adminId);
        if(reason == null || reason.isBlank()) {
            throw new BadRequestException("A rejection reason is required");
        }
        StudentDocument document = findPending(documentId);

        document.setStatus(StudentDocStatus.REJECTED);
        document.setReviewedBy(admin);
        document.setReviewedAt(LocalDateTime.now());
        document.setRejectionReason(reason.trim());

        StudentDocument saved = documentRepository.save(document);
        eventPublisher.publishEvent(new StudentDocumentReviewedEvent(
                saved.getId(), saved.getUser().getId(), StudentDocStatus.REJECTED, null, saved.getRejectionReason()));
        return toResponse(saved);
    }

    // ---------- helpers -----------

    // Uploaded October-December -> 31 October next year; January-September -> 31 October this year.
    // e.g. October 2025 -> 2026-10-31, January 2026 -> 2026-10-31
    static LocalDate studentValidUntil(LocalDate submitted) {
        int year = submitted.getMonthValue() >= VALID_UNTIL_MONTH ? submitted.getYear() + 1 : submitted.getYear();
        return LocalDate.of(year, VALID_UNTIL_MONTH, VALID_UNTIL_DAY);
    }

    // 1 October of the year the status ends
    static LocalDate renewalOpensOn(LocalDate validUntil) {
        return LocalDate.of(validUntil.getYear(), VALID_UNTIL_MONTH, 1);
    }

    static boolean inRenewalWindow(LocalDate validUntil, LocalDate today) {
        return !today.isBefore(renewalOpensOn(validUntil));
    }

    private static boolean isDiscountActive(User user) {
        return user.isStudent()
                && user.getStudentValidUntil() != null
                && !user.getStudentValidUntil().isBefore(LocalDate.now());
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private User requireAdmin(Long adminId) {
        User admin = findUser(adminId);
        if (admin.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only an admin can review student documents");
        }
        return admin;
    }

    private StudentDocument findPending(Long documentId) {
        StudentDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));
        if(document.getStatus() != StudentDocStatus.PENDING) {
            throw new BadRequestException("This document was already reviewed");
        }
        return document;
    }

    private StudentDocumentResponse toResponse(StudentDocument d) {
        return StudentDocumentResponse.builder()
                .id(d.getId())
                .userId(d.getUser().getId())
                .userEmail(d.getUser().getEmail())
                .fileUrl(d.getFileUrl())
                .status(d.getStatus())
                .submittedAt(d.getSubmittedAt())
                .reviewedAt(d.getReviewedAt())
                .reviewedByEmail(d.getReviewedBy() != null ? d.getReviewedBy().getEmail() : null)
                .rejectionReason(d.getRejectionReason())
                .build();
    }
}
