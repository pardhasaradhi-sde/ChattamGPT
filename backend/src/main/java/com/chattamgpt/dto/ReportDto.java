package com.chattamgpt.dto;

import java.time.LocalDateTime;

public record ReportDto(Long id, Long conversationId, String title, LocalDateTime createdAt) {}
