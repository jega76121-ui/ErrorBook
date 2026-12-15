package com.errorbook.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorDetailDto(
        Long id,
        String title,
        String errorMessage,
        String keywords,
        String description,
        String commonCauses,
        String explanation,
        String solutionSteps,
        String correctedCode,
        Long languageId,
        String languageName,
        String languageColor,
        String highlightAlias,
        Long categoryId,
        String categoryName,
        long viewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<RelatedErrorDto> relatedErrors) {
}
