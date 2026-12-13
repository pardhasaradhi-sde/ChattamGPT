package com.chattamgpt.repository;

import com.chattamgpt.entity.DocumentPage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DocumentPageRepository extends JpaRepository<DocumentPage, Long> {
    List<DocumentPage> findByDocumentIdOrderByPageNumber(Long documentId);
    Optional<DocumentPage> findByDocumentIdAndPageNumber(Long documentId, Integer pageNumber);
    long countByDocumentId(Long documentId);
}
