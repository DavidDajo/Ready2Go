package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.DocumentFile;
import com.example.ready2gobackend.dto.StudentDocumentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface StudentDocumentService {

    //PDF, JPEG or PNG (checked from the content). The file goes to FileStorageService; the row keeps its key.
    StudentDocumentResponse submitDocument(Long userId, MultipartFile file);

    //The document's file, for its owner or an admin
    DocumentFile getDocumentFile(Long documentId, Long requesterId);

    List<StudentDocumentResponse> getUserDocuments(Long userId);

    StudentDocumentResponse getLatestDocument(Long userId);

    //Admin: review queue (oldest first)
    List<StudentDocumentResponse> getPendingDocuments();

    //Admin: approve -> 30% discount becomes active until 31 October (counted from the upload date)
    StudentDocumentResponse approveDocument(Long documentId, Long adminId);

    //Admin: reject with a reason shown to the student
    StudentDocumentResponse rejectDocument(Long documentId, Long adminId, String reason);
}
