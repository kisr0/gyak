package service;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CompanyValidatorTest {

    @Test
    void nullNameIsInvalid() {
        assertTrue(CompanyValidator.validateName(null).isPresent());
    }

    @Test
    void blankNameIsInvalid() {
        assertTrue(CompanyValidator.validateName("   ").isPresent());
    }

    @Test
    void validNamePasses() {
        assertTrue(CompanyValidator.validateName("Teszt Parkolo").isEmpty());
    }

    @Test
    void validCompanyDataPasses() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 10, 2, 500)
                .isEmpty());
    }

    @Test
    void zeroParkingSpacesIsInvalid() {
        Optional<String> err = CompanyValidator
                .validateCompanyData("Teszt", 0, 0, 500);
        assertTrue(err.isPresent());
        assertTrue(err.get().contains("Legalább egy"));
    }

    @Test
    void negativeParkingSpacesIsInvalid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", -1, 0, 500)
                .isPresent());
    }

    @Test
    void negativeDisabilityIsInvalid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 10, -1, 500)
                .isPresent());
    }

    @Test
    void disabilityMoreThanTotalIsInvalid() {
        Optional<String> err = CompanyValidator
                .validateCompanyData("Teszt", 5, 6, 500);
        assertTrue(err.isPresent());
        assertTrue(err.get().contains("nem lehet több"));
    }

    @Test
    void equalDisabilityAndTotalIsValid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 5, 5, 500)
                .isEmpty());
    }

    @Test
    void negativePriceIsInvalid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 10, 0, -1)
                .isPresent());
    }

    @Test
    void infinitePriceIsInvalid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 10, 0, Double.POSITIVE_INFINITY)
                .isPresent());
    }

    @Test
    void zeroPriceIsValid() {
        assertTrue(CompanyValidator
                .validateCompanyData("Teszt", 10, 0, 0)
                .isEmpty());
    }

    @Test
    void emptyNameTakesPrecedence() {
        Optional<String> err = CompanyValidator
                .validateCompanyData("", 0, 0, -1);
        assertTrue(err.isPresent());
        assertTrue(err.get().contains("neve"));
    }

    @Test
    void occupiedLessThanTotalIsValid() {
        assertTrue(CompanyValidator
                .validateOccupiedNotExceeded(10, 5)
                .isEmpty());
    }

    @Test
    void occupiedEqualsTotalIsValid() {
        assertTrue(CompanyValidator
                .validateOccupiedNotExceeded(10, 10)
                .isEmpty());
    }

    @Test
    void occupiedMoreThanTotalIsInvalid() {
        assertTrue(CompanyValidator
                .validateOccupiedNotExceeded(5, 6)
                .isPresent());
    }
}