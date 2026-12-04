package Model;

public enum VehicleType {
    CAR("Személyautó"),
    MOTORCYCLE("Motor"),
    TRUCK("Teherautó");

    private final String label;

    VehicleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label; // ezt jeleníti meg a ComboBox
    }

    public static VehicleType fromDb(String value) {
        if (value == null) return CAR;
        try {
            return VehicleType.valueOf(value);
        } catch (IllegalArgumentException e) {
            return CAR;
        }
    }
}