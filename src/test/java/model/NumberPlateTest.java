package model;

import Model.NumberPlate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NumberPlateTest {

    @Test
    void constructorAndGetters() {
        NumberPlate p = new NumberPlate(
                1, "ABC123", "Szemelyauto", "H", 'W', false);

        assertEquals(1, p.getId());
        assertEquals("ABC123", p.getPlate());
        assertEquals("Szemelyauto", p.getType());
        assertEquals("H", p.getNationalInsignia());
        assertEquals('W', p.getPlateColor());
        assertFalse(p.isGuest());
    }

    @Test
    void settersUpdateFields() {
        NumberPlate p = new NumberPlate(
                1, "ABC123", "Szemelyauto", "H", 'W', false);

        p.setId(42);
        p.setPlate("XYZ789");
        p.setType("Teherauto");
        p.setNationalInsignia("RO");
        p.setPlateColor('Y');
        p.setGuest(true);

        assertEquals(42, p.getId());
        assertEquals("XYZ789", p.getPlate());
        assertEquals("Teherauto", p.getType());
        assertEquals("RO", p.getNationalInsignia());
        assertEquals('Y', p.getPlateColor());
        assertTrue(p.isGuest());
    }
}