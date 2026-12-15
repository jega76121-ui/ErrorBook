package com.errorbook.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Stores timestamps in SQLite as readable text ("2026-12-14 10:15:30").
 * Text sorts correctly and avoids the integer/text timestamp mix-ups of SQLite JDBC.
 */
@Converter
public class LocalDateTimeStringConverter implements AttributeConverter<LocalDateTime, String> {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String convertToDatabaseColumn(LocalDateTime attribute) {
        return attribute == null ? null : attribute.format(FORMAT);
    }

    @Override
    public LocalDateTime convertToEntityAttribute(String dbData) {
        return dbData == null || dbData.isBlank() ? null : LocalDateTime.parse(dbData.trim(), FORMAT);
    }
}
