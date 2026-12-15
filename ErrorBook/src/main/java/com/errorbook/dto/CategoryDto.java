package com.errorbook.dto;

public record CategoryDto(Long id, String name, String description, String icon, long errorCount) {
}
