package com.chattamgpt.controller;

import com.chattamgpt.dto.*;
import com.chattamgpt.entity.User;
import com.chattamgpt.service.LegalQaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/legal")
@RequiredArgsConstructor
public class LegalController {

    private final LegalQaService legalQaService;

    @PostMapping("/query")
    public ResponseEntity<LegalQueryResponse> query(@Valid @RequestBody LegalQueryRequest request,
                                                     @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(legalQaService.query(request, user));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationDto>> conversations(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(legalQaService.getConversations(user.getId()));
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<ConversationDto> conversation(@PathVariable Long id,
                                                         @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(legalQaService.getConversation(id, user.getId()));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long id,
                                                    @AuthenticationPrincipal User user) {
        legalQaService.deleteConversation(id, user.getId());
        return ResponseEntity.noContent().build();
    }
}
