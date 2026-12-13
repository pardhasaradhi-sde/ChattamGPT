package com.chattamgpt.dto;

public record CitationDto(
        Long id,
        Long documentId,
        String documentName,
        Integer pageNumber,
        String sectionTitle,
        String quotedText
) {}
