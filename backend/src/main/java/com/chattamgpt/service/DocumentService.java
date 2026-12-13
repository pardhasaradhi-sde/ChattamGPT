package com.chattamgpt.service;

import com.chattamgpt.dto.DocumentDto;
import com.chattamgpt.dto.DocumentPageDto;
import com.chattamgpt.entity.Document;
import com.chattamgpt.entity.User;
import com.chattamgpt.enums.DocumentStatus;
import com.chattamgpt.exception.ChattamGptException;
import com.chattamgpt.repository.DocumentPageRepository;
import com.chattamgpt.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentPageRepository pageRepository;
    private final DocumentProcessingService processingService;

    @Value("${app.file-storage-path:./storage}")
    private String storagePath;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );
    private static final long MAX_FILE_SIZE = 25 * 1024 * 1024; // 25MB

    public DocumentDto uploadDocument(MultipartFile file, User user) {
        if (file.isEmpty()) throw ChattamGptException.badRequest("File is empty");
        if (file.getSize() > MAX_FILE_SIZE) throw ChattamGptException.badRequest("File too large (max 25MB)");

        String contentType = file.getContentType();
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw ChattamGptException.badRequest("Unsupported file type. Only PDF and DOCX allowed.");
        }

        String safeFilename = UUID.randomUUID() + "_" + sanitizeFilename(file.getOriginalFilename());
        Path storageDir = Path.of(storagePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageDir);
            Path filePath = storageDir.resolve(safeFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            Document doc = Document.builder()
                    .user(user)
                    .fileName(file.getOriginalFilename())
                    .fileType(contentType)
                    .filePath(filePath.toString())
                    .fileSize(file.getSize())
                    .status(DocumentStatus.UPLOADED)
                    .build();
            doc = documentRepository.save(doc);

            processingService.processAsync(doc.getId());
            return toDto(doc);
        } catch (IOException e) {
            throw ChattamGptException.internal("Failed to store file: " + e.getMessage());
        }
    }

    public List<DocumentDto> getUserDocuments(Long userId) {
        return documentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).toList();
    }

    public DocumentDto getDocument(Long id, Long userId) {
        Document doc = documentRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ChattamGptException.notFound("Document not found"));
        return toDto(doc);
    }

    public void deleteDocument(Long id, Long userId) {
        Document doc = documentRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ChattamGptException.notFound("Document not found"));
        try {
            Files.deleteIfExists(Path.of(doc.getFilePath()));
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", doc.getFilePath(), e.getMessage());
        }
        documentRepository.delete(doc);
    }

    public DocumentPageDto getPage(Long documentId, Integer pageNumber, Long userId) {
        documentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> ChattamGptException.notFound("Document not found"));
        return pageRepository.findByDocumentIdAndPageNumber(documentId, pageNumber)
                .map(p -> new DocumentPageDto(p.getId(), p.getPageNumber(), p.getTextContent()))
                .orElseThrow(() -> ChattamGptException.notFound("Page not found"));
    }

    public DocumentDto toDto(Document doc) {
        return new DocumentDto(doc.getId(), doc.getFileName(), doc.getFileType(),
                doc.getStatus(), doc.getFileSize(), doc.getPageCount(), doc.getCreatedAt());
    }

    private String sanitizeFilename(String name) {
        if (name == null) return "document";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
