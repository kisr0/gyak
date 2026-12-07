package model;

import Model.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VehicleTypeTest {

    @Test
    void labelsAreCorrect() {
        assertEquals("Személyautó", VehicleType.CAR.getLabel());
        assertEquals("Motor", VehicleType.MOTORCYCLE.getLabel());
        assertEquals("Teherautó", VehicleType.TRUCK.getLabel());
    }

    @Test
    void toStringReturnsLabel() {
        assertEquals("Személyautó", VehicleType.CAR.toString());
        assertEquals("Motor", VehicleType.MOTORCYCLE.toString());
        assertEquals("Teherautó", VehicleType.TRUCK.toString());
    }

    @Test
    void fromDbParsesKnownValues() {
        assertEquals(VehicleType.CAR, VehicleType.fromDb("CAR"));
        assertEquals(VehicleType.MOTORCYCLE, VehicleType.fromDb("MOTORCYCLE"));
        assertEquals(VehicleType.TRUCK, VehicleType.fromDb("TRUCK"));
    }

    @Test
    void fromDbFallsBackToCarOnUnknown() {
        assertEquals(VehicleType.CAR, VehicleType.fromDb("REPAULTO"));
        assertEquals(VehicleType.CAR, VehicleType.fromDb(""));
    }

    @Test
    void fromDbHandlesNull() {
        assertEquals(VehicleType.CAR, VehicleType.fromDb(null));
    }

    @Test
    void valuesCountIsThree() {
        assertEquals(3, VehicleType.values().length);
    }
}