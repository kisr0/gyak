package model;

import Model.NumberPlate;
import Model.Parking_ticket;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class Parking_ticketTest {

    private Parking_ticket newTicket() {
        NumberPlate plate = new NumberPlate(
                1, "ABC123", "Szemelyauto", "H", 'W', false);
        return new Parking_ticket(plate, LocalDateTime.now());
    }

    @Test
    void constructorSetsEntryTimeAndNoExit() {
        NumberPlate plate = new NumberPlate(
                1, "ABC123", "Szemelyauto", "H", 'W', false);
        LocalDateTime entry = LocalDateTime.of(2026, 5, 1, 10, 0);
        Parking_ticket t = new Parking_ticket(plate, entry);

        assertEquals(plate, t.getVehicle());
        assertEquals(entry, t.getEntryTime());
        assertNull(t.getExitTime());
    }

    @Test
    void setExitTimeStoresValue() {
        Parking_ticket t = newTicket();
        LocalDateTime exit = LocalDateTime.of(2026, 5, 1, 12, 0);
        t.setExitTime(exit);
        assertEquals(exit, t.getExitTime());
    }

    @Test
    void durationUsesExitTimeWhenSet() {
        NumberPlate plate = new NumberPlate(
                1, "ABC123", "Szemelyauto", "H", 'W', false);
        LocalDateTime entry = LocalDateTime.of(2026, 5, 1, 10, 0);
        Parking_ticket t = new Parking_ticket(plate, entry);
        t.setExitTime(LocalDateTime.of(2026, 5, 1, 12, 30));

        assertEquals(150, t.getParkingDurationInMinutes());
    }

    @Test
    void durationUsesNowWhenExitIsNull() {
        Parking_ticket t = newTicket();
        long minutes = t.getParkingDurationInMinutes();
        assertTrue(minutes >= 0 && minutes < 2,
                "Azonnal lekerdezett idotartam ~0 perc kell legyen, volt: " + minutes);
    }

    @Test
    void costIsZeroUnderOneHour() {
        Parking_ticket t = newTicket();
        assertEquals(0.0, t.calculateCost(0, 500));
        assertEquals(0.0, t.calculateCost(30, 500));
        assertEquals(0.0, t.calculateCost(59, 500));
    }

    @Test
    void costIsZeroAtExactlySixtyMinutes() {
        assertEquals(0.0, newTicket().calculateCost(60, 500));
    }

    @Test
    void costIsOneHourAtSixtyOneMinutes() {
        assertEquals(500.0, newTicket().calculateCost(61, 500));
    }

    @Test
    void costIsOneHourAtOneHundredTwentyMinutes() {
        assertEquals(500.0, newTicket().calculateCost(120, 500));
    }

    @Test
    void costIsTwoHoursAtOneHundredTwentyOneMinutes() {
        assertEquals(1000.0, newTicket().calculateCost(121, 500));
    }

    @Test
    void costWithDifferentRate() {
        assertEquals(2000.0, newTicket().calculateCost(121, 1000));
    }

    @Test
    void costMatchesParkingFeeCalculator() {
        for (long m : new long[]{0, 30, 60, 61, 90, 120, 121, 180, 240}) {
            assertEquals(
                    service.ParkingFeeCalculator.calculate(m, 500),
                    newTicket().calculateCost(m, 500),
                    1e-9,
                    "Eltes a " + m + ". percnel"
            );
        }
    }
}