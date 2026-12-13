package com.chattamgpt.dto;

import java.util.List;

public record LegalQueryResponse(
        Long conversationId,
        Long messageId,
        String answer,
        String summary,
        String confidence,
        String disclaimer,
        List<CitationDto> citations
) {}
