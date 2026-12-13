package com.chattamgpt.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record LegalQueryRequest(
        Long conversationId,
        @NotBlank @Size(min = 5, max = 2000) String question,
        List<Long> documentIds
) {}
