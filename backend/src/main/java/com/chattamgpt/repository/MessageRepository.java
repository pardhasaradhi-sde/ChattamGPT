package com.chattamgpt.repository;

import com.chattamgpt.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationIdOrderByCreatedAt(Long conversationId);
    long countByConversationId(Long conversationId);
}
