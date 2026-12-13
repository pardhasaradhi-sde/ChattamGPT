package com.chattamgpt.dto;

import com.chattamgpt.enums.FeedbackRating;
import jakarta.validation.constraints.*;

public record FeedbackRequest(
        @NotNull Long messageId,
        @NotNull FeedbackRating rating,
        String comment
) {}
