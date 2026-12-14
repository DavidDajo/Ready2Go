package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.DocumentRejectRequest;
import com.example.ready2gobackend.dto.DocumentFile;
import com.example.ready2gobackend.dto.StudentDocumentResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.StudentDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/student-documents")
@RequiredArgsConstructor
public class StudentDocumentController {

    private final StudentDocumentService studentDocumentService;
    private final AccessGuard accessGuard;

    // ---- student -----

    // multipart/form-data with one part named "file" (PDF, JPEG or PNG, max 5 MB)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDocumentResponse submit(@CurrentUserId Long userId,
                                          @RequestPart("file") MultipartFile file) {
        return studentDocumentService.submitDocument(userId, file);
    }

    // ---- owner or admin -----

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@CurrentUserId Long userId,
                                         @PathVariable("id") Long id) {
        DocumentFile file = studentDocumentService.getDocumentFile(id, userId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(file.content());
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
