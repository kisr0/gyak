package service;

public final class DiscountCalculator {

    private DiscountCalculator() {}

    public record Result(double discountedPrice, double percentage) {}

    public static Result calculate(
            double originalPrice,
            double discountAmount,
            boolean isDisabled,
            boolean isEmployee) {

        if (originalPrice < 0 || !Double.isFinite(originalPrice)) {
            throw new IllegalArgumentException("Érvénytelen óradíj: " + originalPrice);
        }

        if (isDisabled || isEmployee) {
            return new Result(0, originalPrice > 0 ? 100.0 : 0.0);
        }

        double clamped = Math.min(Math.max(0, discountAmount), originalPrice);
        double discounted = originalPrice - clamped;
        double percentage = originalPrice > 0 ? clamped / originalPrice * 100.0 : 0;

        return new Result(discounted, percentage);
    }
}