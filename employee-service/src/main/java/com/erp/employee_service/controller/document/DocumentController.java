package com.erp.employee_service.controller.document;

import com.erp.employee_service.entity.FileMeta;
import com.erp.employee_service.service.document.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/employee/{employeeId}/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<FileMeta> upload(
            @PathVariable String employeeId,
            @RequestPart("file") MultipartFile file) {
        FileMeta meta = documentService.uploadDocument(employeeId, file, "ADMIN");
        return ResponseEntity.ok(meta);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<FileMeta>> getAll(@PathVariable String employeeId) {
        return ResponseEntity.ok(documentService.getAllDocuments(employeeId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{docId}")
    public ResponseEntity<FileMeta> get(@PathVariable String employeeId, @PathVariable Long docId) {
        return ResponseEntity.ok(documentService.getDocument(employeeId, docId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{docId}")
    public ResponseEntity<Void> delete(@PathVariable String employeeId, @PathVariable Long docId) {
        documentService.deleteDocument(employeeId, docId);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{docId}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable String employeeId, @PathVariable Long docId) {
        return documentService.downloadDocument(employeeId, docId);
    }
}
