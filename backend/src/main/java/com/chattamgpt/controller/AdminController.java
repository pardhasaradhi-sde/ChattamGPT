package com.chattamgpt.controller;

import com.chattamgpt.dto.UserDto;
import com.chattamgpt.enums.DocumentStatus;
import com.chattamgpt.enums.FeedbackRating;
import com.chattamgpt.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final FeedbackRepository feedbackRepository;

    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> users() {
        return ResponseEntity.ok(userRepository.findAll().stream()
                .map(u -> new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole()))
                .toList());
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalDocuments", documentRepository.count());
        stats.put("readyDocuments", documentRepository.countByStatus(DocumentStatus.READY));
        stats.put("failedDocuments", documentRepository.countByStatus(DocumentStatus.FAILED));
        stats.put("totalConversations", conversationRepository.count());
        stats.put("totalMessages", messageRepository.count());
        stats.put("helpfulFeedback", feedbackRepository.countByRating(FeedbackRating.HELPFUL));
        stats.put("notHelpfulFeedback", feedbackRepository.countByRating(FeedbackRating.NOT_HELPFUL));
        return ResponseEntity.ok(stats);
    }
}
