package com.errorbook.service;

import com.errorbook.dto.ErrorDetailDto;
import com.errorbook.dto.ErrorSummaryDto;
import com.errorbook.dto.RelatedErrorDto;
import com.errorbook.entity.ProgrammingError;

import java.util.Comparator;
import java.util.List;

/** Converts entities to DTOs. Must be called inside a transaction (lazy associations). */
public final class ErrorMapper {

    private static final int EXCERPT_LENGTH = 160;

    private ErrorMapper() {
    }

    public static ErrorSummaryDto toSummary(ProgrammingError e) {
        return new ErrorSummaryDto(
                e.getId(),
                e.getTitle(),
                e.getErrorMessage(),
                excerpt(e.getDescription()),
                e.getLanguage().getId(),
                e.getLanguage().getName(),
                e.getLanguage().getColor(),
                e.getCategory().getId(),
                e.getCategory().getName(),
                e.getViewCount(),
                e.getCreatedAt());
    }

    public static ErrorDetailDto toDetail(ProgrammingError e) {
        List<RelatedErrorDto> related = e.getRelatedErrors().stream()
                .sorted(Comparator.comparing(r -> r.getTitle().toLowerCase()))
                .map(r -> new RelatedErrorDto(r.getId(), r.getTitle(), r.getLanguage().getName(), r.getLanguage().getColor()))
                .toList();
        return new ErrorDetailDto(
                e.getId(),
                e.getTitle(),
                e.getErrorMessage(),
                e.getKeywords(),
                e.getDescription(),
                e.getCommonCauses(),
                e.getExplanation(),
                e.getSolutionSteps(),
                e.getCorrectedCode(),
                e.getLanguage().getId(),
                e.getLanguage().getName(),
                e.getLanguage().getColor(),
                e.getLanguage().getHighlightAlias(),
                e.getCategory().getId(),
                e.getCategory().getName(),
                e.getViewCount(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                related);
    }

    static String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String flat = text.replaceAll("\\s+", " ").trim();
        return flat.length() <= EXCERPT_LENGTH ? flat : flat.substring(0, EXCERPT_LENGTH - 3).trim() + "...";
    }
}
