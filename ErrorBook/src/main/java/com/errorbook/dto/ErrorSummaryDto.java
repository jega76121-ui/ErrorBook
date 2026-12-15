package com.errorbook.dto;

import java.time.LocalDateTime;

public record ErrorSummaryDto(
        Long id,
        String title,
        String errorMessage,
        String excerpt,
        Long languageId,
        String languageName,
        String languageColor,
        Long categoryId,
        String categoryName,
        long viewCount,
        LocalDateTime createdAt) {
}
