package com.chattamgpt.controller;

import com.chattamgpt.dto.*;
import com.chattamgpt.entity.User;
import com.chattamgpt.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<DocumentDto> upload(@RequestParam("file") MultipartFile file,
                                               @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.uploadDocument(file, user));
    }

    @GetMapping
    public ResponseEntity<List<DocumentDto>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getUserDocuments(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentDto> get(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocument(id, user.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User user) {
        documentService.deleteDocument(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<DocumentDto> status(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocument(id, user.getId()));
    }

    @GetMapping("/{id}/pages/{pageNumber}")
    public ResponseEntity<DocumentPageDto> getPage(@PathVariable Long id,
                                                    @PathVariable Integer pageNumber,
                                                    @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getPage(id, pageNumber, user.getId()));
    }
}
