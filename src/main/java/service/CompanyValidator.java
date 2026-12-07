package service;

import java.util.Optional;

public final class CompanyValidator {

    private CompanyValidator() {}

    public static Optional<String> validateName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.of("A cég neve kötelező!");
        }
        return Optional.empty();
    }

    public static Optional<String> validateCompanyData(
            String name, int parkingSpaces,
            int disabilitySpaces, double price) {

        Optional<String> nameErr = validateName(name);
        if (nameErr.isPresent()) return nameErr;

        if (parkingSpaces <= 0) {
            return Optional.of("Legalább egy parkolóhelynek lennie kell!");
        }
        if (disabilitySpaces < 0) {
            return Optional.of("A mozgáskorlátozott helyek száma nem lehet negatív!");
        }
        if (disabilitySpaces > parkingSpaces) {
            return Optional.of(
                    "A mozgáskorlátozott helyek száma nem lehet több az összes parkolóhelynél!");
        }
        if (!Double.isFinite(price) || price < 0) {
            return Optional.of("Az óradíj nem lehet negatív!");
        }
        return Optional.empty();
    }

    public static Optional<String> validateOccupiedNotExceeded(
            int parkingSpaces, int currentlyOccupied) {
        if (parkingSpaces < currentlyOccupied) {
            return Optional.of(
                    "Az összes parkolóhely száma nem lehet kevesebb, mint az aktuálisan parkoló járművek száma!");
        }
        return Optional.empty();
    }
}