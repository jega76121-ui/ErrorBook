package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LanguageRequest(
        @NotBlank(message = "Language name is required")
        @Size(max = 50, message = "Language name must be at most 50 characters")
        String name,

        @Size(max = 300, message = "Description must be at most 300 characters")
        String description,

        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Color must look like #1a2b3c")
        String color,

        @Size(max = 30, message = "Highlight name must be at most 30 characters")
        @Pattern(regexp = "^[a-z0-9+#-]*$", message = "Highlight name may only contain lowercase letters, digits, + # -")
        String highlightAlias) {
}
