package service;

import java.time.Duration;

public final class DurationFormatter {

    private DurationFormatter() {}

    public static String format(Duration duration) {
        if (duration == null) {
            throw new IllegalArgumentException("Az időtartam nem lehet null");
        }
        long totalMinutes = Math.max(0, duration.toMinutes());
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        if (hours > 0) {
            return hours + " óra " + minutes + " perc";
        }
        return minutes + " perc";
    }
}