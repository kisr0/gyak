package service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class DurationFormatterTest {

    @ParameterizedTest(name = "{0} perc -> \"{1}\"")
    @CsvSource({
            "60,   1 óra 0 perc",
            "61,   1 óra 1 perc",
            "90,   1 óra 30 perc",
            "120,  2 óra 0 perc",
            "150,  2 óra 30 perc"
    })
    void formatsDuration(long minutes, String expected) {
        assertEquals(expected,
                DurationFormatter.format(Duration.ofMinutes(minutes)));
    }

    @Test
    void negativeDurationIsClampedToZero() {
        assertEquals("0 perc",
                DurationFormatter.format(Duration.ofMinutes(-5)));
    }

    @Test
    void nullThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> DurationFormatter.format(null));
    }
}