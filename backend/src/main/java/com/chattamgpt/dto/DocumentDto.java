package com.chattamgpt.dto;

import com.chattamgpt.enums.DocumentStatus;
import java.time.LocalDateTime;

public record DocumentDto(
        Long id,
        String fileName,
        String fileType,
        DocumentStatus status,
        Long fileSize,
        Integer pageCount,
        LocalDateTime createdAt
) {}
