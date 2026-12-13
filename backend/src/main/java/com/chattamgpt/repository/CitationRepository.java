package com.chattamgpt.repository;

import com.chattamgpt.entity.Citation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CitationRepository extends JpaRepository<Citation, Long> {
    List<Citation> findByMessageId(Long messageId);
}
