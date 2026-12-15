package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 60, message = "Category name must be at most 60 characters")
        String name,

        @Size(max = 300, message = "Description must be at most 300 characters")
        String description,

        @Pattern(regexp = "^(bi-[a-z0-9-]+)?$", message = "Icon must be a Bootstrap icon class such as bi-bug")
        String icon) {
}
