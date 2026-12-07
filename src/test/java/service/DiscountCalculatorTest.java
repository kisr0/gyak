package service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiscountCalculatorTest {

    @Test
    void noDiscount() {
        var r = DiscountCalculator.calculate(500, 0, false, false);
        assertEquals(500, r.discountedPrice(), 1e-9);
        assertEquals(0, r.percentage(), 1e-9);
    }

    @Test
    void partialDiscount() {
        var r = DiscountCalculator.calculate(500, 100, false, false);
        assertEquals(400, r.discountedPrice(), 1e-9);
        assertEquals(20.0, r.percentage(), 1e-9);
    }

    @Test
    void fullDiscountByAmount() {
        var r = DiscountCalculator.calculate(500, 500, false, false);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(100.0, r.percentage(), 1e-9);
    }

    @Test
    void disabledMeansHundredPercent() {
        var r = DiscountCalculator.calculate(500, 0, true, false);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(100.0, r.percentage(), 1e-9);
    }

    @Test
    void employeeMeansHundredPercent() {
        var r = DiscountCalculator.calculate(500, 0, false, true);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(100.0, r.percentage(), 1e-9);
    }

    @Test
    void bothFlagsStillHundredPercent() {
        var r = DiscountCalculator.calculate(500, 0, true, true);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(100.0, r.percentage(), 1e-9);
    }

    @Test
    void discountAbovePriceIsClamped() {
        var r = DiscountCalculator.calculate(500, 900, false, false);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(100.0, r.percentage(), 1e-9);
    }

    @Test
    void negativeDiscountIsClampedToZero() {
        var r = DiscountCalculator.calculate(500, -100, false, false);
        assertEquals(500, r.discountedPrice(), 1e-9);
        assertEquals(0, r.percentage(), 1e-9);
    }

    @Test
    void zeroOriginalPriceWithDisabled() {
        var r = DiscountCalculator.calculate(0, 0, true, false);
        assertEquals(0, r.discountedPrice(), 1e-9);
        assertEquals(0, r.percentage(), 1e-9);
    }

    @Test
    void negativeOriginalPriceThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> DiscountCalculator.calculate(-1, 0, false, false));
    }
}