package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ErrorRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Error message is required")
        @Size(max = 2000, message = "Error message must be at most 2000 characters")
        String errorMessage,

        @Size(max = 500, message = "Keywords must be at most 500 characters")
        String keywords,

        @NotBlank(message = "Description is required")
        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @Size(max = 5000, message = "Common causes must be at most 5000 characters")
        String commonCauses,

        @NotBlank(message = "Explanation is required")
        @Size(max = 8000, message = "Explanation must be at most 8000 characters")
        String explanation,

        @NotBlank(message = "Solution steps are required")
        @Size(max = 8000, message = "Solution steps must be at most 8000 characters")
        String solutionSteps,

        @Size(max = 20000, message = "Corrected code must be at most 20000 characters")
        String correctedCode,

        @NotNull(message = "Please choose a programming language")
        Long languageId,

        @NotNull(message = "Please choose a category")
        Long categoryId,

        List<Long> relatedErrorIds) {
}
