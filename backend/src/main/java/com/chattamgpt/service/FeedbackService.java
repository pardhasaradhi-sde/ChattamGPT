package com.chattamgpt.service;

import com.chattamgpt.dto.FeedbackRequest;
import com.chattamgpt.entity.*;
import com.chattamgpt.exception.ChattamGptException;
import com.chattamgpt.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final MessageRepository messageRepository;

    public void submitFeedback(FeedbackRequest request, User user) {
        Message message = messageRepository.findById(request.messageId())
                .orElseThrow(() -> ChattamGptException.notFound("Message not found"));

        if (message.getConversation() == null
            || message.getConversation().getUser() == null
            || !message.getConversation().getUser().getId().equals(user.getId())) {
            throw ChattamGptException.forbidden("You can only submit feedback on your own messages");
        }

        Feedback feedback = Feedback.builder()
                .user(user)
                .message(message)
                .rating(request.rating())
                .comment(request.comment())
                .build();
        feedbackRepository.save(feedback);
    }
}
