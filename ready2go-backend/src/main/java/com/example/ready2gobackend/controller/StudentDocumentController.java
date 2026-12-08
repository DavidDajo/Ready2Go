package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.DocumentRejectRequest;
import com.example.ready2gobackend.dto.StudentDocumentRequest;
import com.example.ready2gobackend.dto.StudentDocumentResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.StudentDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student-documents")
@RequiredArgsConstructor
public class StudentDocumentController {

    private final StudentDocumentService studentDocumentService;
    private final AccessGuard accessGuard;

    // ---- student -----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDocumentResponse submit(@CurrentUserId Long userId,
                                          @Valid @RequestBody StudentDocumentRequest request) {
        return studentDocumentService.submitDocument(userId, request.getFileUrl());
    }

    @GetMapping("/me")
    public List<StudentDocumentResponse> myDocuments(@CurrentUserId Long userId) {
        return studentDocumentService.getUserDocuments(userId);
    }

    @GetMapping("/me/latest")
    public StudentDocumentResponse myLatestDocuments(@CurrentUserId Long userId) {
        return studentDocumentService.getLatestDocument(userId);
    }

    // --------- admin ----------

    @GetMapping("/pending")
    public List<StudentDocumentResponse> pending(@CurrentUserId Long userId) {
        accessGuard.requireAdmin(userId);
        return studentDocumentService.getPendingDocuments();
    }

    @PostMapping("/{id}/approve")
    public StudentDocumentResponse approve(@CurrentUserId Long userId,
                                           @PathVariable("id") Long id) {
        return studentDocumentService.approveDocument(id, userId);
    }

    @PostMapping("/{id}/reject")
    public StudentDocumentResponse reject(@CurrentUserId Long userId,
                                          @PathVariable("id") Long id,
                                          @Valid @RequestBody DocumentRejectRequest request) {
        return studentDocumentService.rejectDocument(id, userId, request.getReason());
    }
}
