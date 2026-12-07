package model;

import Model.ParkingRecord;
import Model.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParkingRecordTest {

    @Test
    void newConstructorKeepsAllFields() {
        ParkingRecord r = new ParkingRecord(
                "ABC123", "H", "feher",
                "2026.05.01 10:00", "-",
                "2 ora 0 perc", "Bent parkol",
                "0 Ft (0.00%)", "500.00 Ft", "-",
                "Teherautó"
        );

        assertEquals("ABC123", r.getLicensePlate());
        assertEquals("H", r.getNationality());
        assertEquals("feher", r.getColor());
        assertEquals("2026.05.01 10:00", r.getCheckIn());
        assertEquals("-", r.getCheckOut());
        assertEquals("2 ora 0 perc", r.getDuration());
        assertEquals("Bent parkol", r.getStatus());
        assertEquals("0 Ft (0.00%)", r.getDiscount());
        assertEquals("500.00 Ft", r.getDiscountedHourlyRate());
        assertEquals("-", r.getCurrentCost());
        assertEquals("Teherautó", r.getVehicleType());
    }

    @Test
    void oldConstructorDefaultsToCar() {
        ParkingRecord r = new ParkingRecord(
                "XYZ789", "RO", "sarga",
                "2026.05.01 08:00", "2026.05.01 09:00",
                "1 ora 0 perc", "Kihajtott",
                "0 Ft (0.00%)", "500.00 Ft", "0 Ft"
        );

        assertEquals(VehicleType.CAR.getLabel(), r.getVehicleType());
    }
}