package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.StudentDocumentResponse;

import java.util.List;

public interface StudentDocumentService {

    //The file itself is stored elsewhere (file storage); here we only record its URL/path
    StudentDocumentResponse submitDocument(Long userId, String fileUrl);

    List<StudentDocumentResponse> getUserDocuments(Long userId);

    StudentDocumentResponse getLatestDocument(Long userId);

    //Admin: review queue (oldest first)
    List<StudentDocumentResponse> getPendingDocuments();

    //Admin: approve -> 30% discount becomes active until 31 October (counted from the upload date)
    StudentDocumentResponse approveDocument(Long documentId, Long adminId);

    //Admin: reject with a reason shown to the student
    StudentDocumentResponse rejectDocument(Long documentId, Long adminId, String reason);
}
