package com.chattamgpt.controller;

import com.chattamgpt.dto.FeedbackRequest;
import com.chattamgpt.entity.User;
import com.chattamgpt.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    public ResponseEntity<Void> submit(@Valid @RequestBody FeedbackRequest request,
                                        @AuthenticationPrincipal User user) {
        feedbackService.submitFeedback(request, user);
        return ResponseEntity.ok().build();
    }
}
