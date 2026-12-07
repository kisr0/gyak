package service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class ParkingFeeCalculatorTest {

    private static final double RATE = 500.0;

    @Test
    @DisplayName("0 perc -> 0 Ft")
    void zeroMinutesIsFree() {
        assertEquals(0, ParkingFeeCalculator.calculate(0, RATE));
    }

    @Test
    @DisplayName("Pontosan 60 perc -> meg ingyenes")
    void exactlySixtyMinutesIsFree() {
        assertEquals(0, ParkingFeeCalculator.calculate(60, RATE));
    }

    @Test
    @DisplayName("60 perc alatt -> ingyenes")
    void underSixtyMinutesIsFree() {
        assertEquals(0, ParkingFeeCalculator.calculate(30, RATE));
        assertEquals(0, ParkingFeeCalculator.calculate(59, RATE));
    }

    @Test
    @DisplayName("61 perc -> 1 megkezdett ora")
    void sixtyOneMinutesChargesOneHour() {
        assertEquals(RATE, ParkingFeeCalculator.calculate(61, RATE));
    }

    @Test
    @DisplayName("Pontosan 120 perc -> 1 fizetendo ora")
    void exactlyOneHundredTwentyMinutes() {
        assertEquals(RATE, ParkingFeeCalculator.calculate(120, RATE));
    }

    @Test
    @DisplayName("121 perc -> 2 megkezdett ora")
    void oneHundredTwentyOneMinutesChargesTwoHours() {
        assertEquals(2 * RATE, ParkingFeeCalculator.calculate(121, RATE));
    }

    @Test
    @DisplayName("180 perc -> 2 ora fizetendo")
    void oneHundredEightyMinutesChargesTwoHours() {
        assertEquals(2 * RATE, ParkingFeeCalculator.calculate(180, RATE));
    }

    @Test
    @DisplayName("181 perc -> 3 ora fizetendo")
    void oneHundredEightyOneMinutesChargesThreeHours() {
        assertEquals(3 * RATE, ParkingFeeCalculator.calculate(181, RATE));
    }

    @ParameterizedTest(name = "{0} perc, {1} Ft/ora -> {2} Ft")
    @CsvSource({
            "0,    500, 0",
            "60,   500, 0",
            "61,   500, 500",
            "120,  500, 500",
            "121,  500, 1000",
            "180,  500, 1000",
            "240,  500, 1500",
            "300,  1000, 4000",
            "60,   0,   0",
            "120,  0,   0"
    })
    void parameterizedFeeCalculation(long minutes, double rate, double expected) {
        assertEquals(expected,
                ParkingFeeCalculator.calculate(minutes, rate),
                1e-9);
    }

    @Test
    @DisplayName("Negativ perc -> kivetel")
    void negativeMinutesThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> ParkingFeeCalculator.calculate(-1, RATE));
    }

    @Test
    @DisplayName("Negativ oradij -> kivetel")
    void negativeRateThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> ParkingFeeCalculator.calculate(120, -100));
    }

    @Test
    @DisplayName("Vegtelen oradij -> kivetel")
    void infiniteRateThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> ParkingFeeCalculator.calculate(120, Double.POSITIVE_INFINITY));
    }

    @Test
    @DisplayName("0 Ft oradij mellett mindig 0")
    void zeroRateAlwaysFree() {
        assertEquals(0, ParkingFeeCalculator.calculate(1000, 0));
    }
}