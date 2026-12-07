package model;

import Model.Company;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompanyTest {

    private Company sample() {
        return new Company(1, "Teszt Parkolo", 10, 2, 500.0, 0);
    }

    @Test
    void constructorSetsFields() {
        Company c = sample();
        assertEquals(1, c.getId());
        assertEquals("Teszt Parkolo", c.getName());
        assertEquals(10, c.getParkingspaceNum());
        assertEquals(2, c.getDisabilityPspaceNum());
        assertEquals(500.0, c.getPricePHour(), 1e-9);
        assertEquals(0, c.getFree());
    }

    @Test
    void settersUpdateFields() {
        Company c = sample();
        c.setId(99);
        c.setName("Masik");
        c.setParkingspaceNum(20);
        c.setDisabilityPspaceNum(5);
        c.setPricePHour(750.0);
        c.setFree(1);

        assertEquals(99, c.getId());
        assertEquals("Masik", c.getName());
        assertEquals(20, c.getParkingspaceNum());
        assertEquals(5, c.getDisabilityPspaceNum());
        assertEquals(750.0, c.getPricePHour(), 1e-9);
        assertEquals(1, c.getFree());
    }

    @Test
    void toStringReturnsName() {
        assertEquals("Teszt Parkolo", sample().toString());
    }
}