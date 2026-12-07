package service;

public final class ParkingFeeCalculator {

    private ParkingFeeCalculator() {}

    public static double calculate(long minutes, double pricePerHour) {
        if (minutes < 0) {
            throw new IllegalArgumentException("A percek száma nem lehet negatív: " + minutes);
        }
        if (pricePerHour < 0 || !Double.isFinite(pricePerHour)) {
            throw new IllegalArgumentException("Az óradíj érvénytelen: " + pricePerHour);
        }
        if (minutes <= 60) {
            return 0;
        }
        long extraMinutes = minutes - 60;
        long billableHours = (long) Math.ceil(extraMinutes / 60.0);
        return billableHours * pricePerHour;
    }
}