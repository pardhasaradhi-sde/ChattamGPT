package com.chattamgpt.repository;

import com.chattamgpt.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Report> findByIdAndUserId(Long id, Long userId);
}
