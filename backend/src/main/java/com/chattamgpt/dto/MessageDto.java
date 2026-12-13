package com.chattamgpt.dto;

import com.chattamgpt.enums.MessageRole;
import java.time.LocalDateTime;
import java.util.List;

public record MessageDto(
        Long id,
        MessageRole role,
        String content,
        LocalDateTime createdAt,
        List<CitationDto> citations
) {}
