package com.errorbook.dto;

import java.util.List;

public record StatisticsDto(
        long totalErrors,
        long totalLanguages,
        long totalCategories,
        long totalViews,
        List<NameCountDto> errorsByLanguage,
        List<NameCountDto> errorsByCategory,
        List<ErrorSummaryDto> popularErrors,
        List<ErrorSummaryDto> recentErrors) {
}
