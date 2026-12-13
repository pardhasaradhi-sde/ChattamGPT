package com.chattamgpt.repository;

import com.chattamgpt.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByMessageId(Long messageId);
    long countByRating(com.chattamgpt.enums.FeedbackRating rating);
}
