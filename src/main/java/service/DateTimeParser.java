package service;

import java.time.LocalDateTime;

public final class DateTimeParser {

    private DateTimeParser() {}

    public static LocalDateTime parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Az időpont nem lehet üres");
        }
        try {
            return LocalDateTime.parse(value);
        } catch (Exception e) {
            return LocalDateTime.parse(value.replace(' ', 'T'));
        }
    }
}