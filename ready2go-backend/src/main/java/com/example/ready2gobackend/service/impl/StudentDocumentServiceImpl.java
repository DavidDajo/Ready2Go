package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.DocumentFile;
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
import com.example.ready2gobackend.service.FileStorageService;
import com.example.ready2gobackend.service.StudentDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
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

    private static final String STORAGE_FOLDER = "student-documents";
    private static final int MAX_FILENAME_LENGTH = 255;

    // Allowed types, recognised by their first bytes (the client's Content-Type and file name can lie)
    private enum DocumentType {
        PDF("application/pdf", "pdf", new byte[]{'%', 'P', 'D', 'F', '-'}),
        PNG("image/png", "png", new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}),
        JPEG("image/jpeg", "jpg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

        final String mimeType;
        final String extension;
        final byte[] signature;

        DocumentType(String mimeType, String extension, byte[] signature) {
            this.mimeType = mimeType;
            this.extension = extension;
            this.signature = signature;
        }

        static DocumentType detect(byte[] content) {
            for (DocumentType type : values()) {
                if (content.length >= type.signature.length
                        && Arrays.equals(content, 0, type.signature.length, type.signature, 0, type.signature.length)) {
                    return type;
                }
            }
            return null;
        }
    }

    private final StudentDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final FileStorageService fileStorage;

    @Override
    @Transactional
    public StudentDocumentResponse submitDocument(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("A document file is required");
        }
        byte[] content = readBytes(file);
        DocumentType type = DocumentType.detect(content);
        if (type == null) {
            throw new BadRequestException("Only PDF, JPEG and PNG files are accepted");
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

        String key = fileStorage.store(content, STORAGE_FOLDER, type.extension);
        deleteFileOnRollback(key);

        StudentDocument document = StudentDocument.builder()
                .user(user)
                .filePath(key)
                .originalFilename(cleanFilename(file.getOriginalFilename(), type))
                .contentType(type.mimeType)
                .fileSize((long) content.length)
                .status(StudentDocStatus.PENDING)
                .build();

        return toResponse(documentRepository.save(document));
    }

    @Override
    public DocumentFile getDocumentFile(Long documentId, Long requesterId) {
        User requester = findUser(requesterId);
        StudentDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));
        if (requester.getRole() != Role.ADMIN && !document.getUser().getId().equals(requesterId)) {
            throw new ForbiddenException("You can only view your own documents");
        }
        String contentType = document.getContentType() != null ? document.getContentType() : "application/octet-stream";
        String filename = document.getOriginalFilename() != null ? document.getOriginalFilename() : "document";
        return new DocumentFile(fileStorage.load(document.getFilePath()), contentType, filename);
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

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
    }

    // The file is written before the row; if the transaction does not commit, remove it again
    private void deleteFileOnRollback(String key) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    fileStorage.delete(key);
                }
            }
        });
    }

    // Keep only the last path segment (old browsers send "C:\\...\\file.pdf"), drop control characters,
    // and make sure the name ends with the real extension
    static String cleanFilename(String original, DocumentType type) {
        String name = original == null ? "" : original;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        name = name.replaceAll("\\p{Cntrl}", "").strip();
        if (name.isEmpty()) {
            name = "document";
        }
        String suffix = "." + type.extension;
        boolean hasRightExtension = name.toLowerCase().endsWith(suffix)
                || (type == DocumentType.JPEG && name.toLowerCase().endsWith(".jpeg"));
        if (!hasRightExtension) {
            name = name + suffix;
        }
        if (name.length() > MAX_FILENAME_LENGTH) {
            name = name.substring(name.length() - MAX_FILENAME_LENGTH);
        }
        return name;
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
                .fileUrl("/api/student-documents/" + d.getId() + "/file")
                .originalFilename(d.getOriginalFilename())
                .contentType(d.getContentType())
                .fileSize(d.getFileSize())
                .status(d.getStatus())
                .submittedAt(d.getSubmittedAt())
                .reviewedAt(d.getReviewedAt())
                .reviewedByEmail(d.getReviewedBy() != null ? d.getReviewedBy().getEmail() : null)
                .rejectionReason(d.getRejectionReason())
                .build();
    }
}
