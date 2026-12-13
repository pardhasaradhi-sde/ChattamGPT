package com.chattamgpt.repository;

import com.chattamgpt.entity.Document;
import com.chattamgpt.enums.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Document> findByIdAndUserId(Long id, Long userId);
    List<Document> findByStatus(DocumentStatus status);
    long countByStatus(DocumentStatus status);
}
