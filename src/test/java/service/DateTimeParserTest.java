package service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeParserTest {

    @Test
    void parsesIsoFormat() {
        LocalDateTime result =
                DateTimeParser.parse("2026-05-01T10:30:00");
        assertEquals(LocalDateTime.of(2026, 5, 1, 10, 30), result);
    }

    @Test
    void parsesSqliteSpaceFormat() {
        LocalDateTime result =
                DateTimeParser.parse("2026-05-01 10:30:00");
        assertEquals(LocalDateTime.of(2026, 5, 1, 10, 30), result);
    }

    @Test
    void parsesWithoutSeconds() {
        LocalDateTime result =
                DateTimeParser.parse("2026-05-01T10:30");
        assertEquals(LocalDateTime.of(2026, 5, 1, 10, 30), result);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "nem-datum", "2026.05.01 10:30"})
    void throwsOnInvalid(String input) {
        assertThrows(RuntimeException.class,
                () -> DateTimeParser.parse(input));
    }

    @Test
    void throwsOnNull() {
        assertThrows(IllegalArgumentException.class,
                () -> DateTimeParser.parse(null));
    }
}