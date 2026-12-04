package Model;

public class ParkingRecord {

    private final String licensePlate;
    private final String nationality;
    private final String color;
    private final String checkIn;
    private final String checkOut;
    private final String duration;
    private final String status;
    private final String discount;
    private final String discountedHourlyRate;
    private final String currentCost;
    private final String vehicleType;

    // ÚJ konstruktor jármű típussal
    public ParkingRecord(String licensePlate, String nationality, String color,
                         String checkIn, String checkOut, String duration,
                         String status, String discount,
                         String discountedHourlyRate, String currentCost,
                         String vehicleType) {

        this.licensePlate = licensePlate;
        this.nationality = nationality;
        this.color = color;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.duration = duration;
        this.status = status;
        this.discount = discount;
        this.discountedHourlyRate = discountedHourlyRate;
        this.currentCost = currentCost;
        this.vehicleType = vehicleType;
    }

    // RÉGI konstruktor: változatlan, alapértelmezett típussal
    public ParkingRecord(String licensePlate, String nationality, String color,
                         String checkIn, String checkOut, String duration,
                         String status, String discount,
                         String discountedHourlyRate, String currentCost) {

        this(licensePlate, nationality, color, checkIn, checkOut, duration,
                status, discount, discountedHourlyRate, currentCost,
                VehicleType.CAR.getLabel());
    }
    public String getLicensePlate() {
        return licensePlate;
    }

    public String getNationality() {
        return nationality;
    }

    public String getColor() {
        return color;
    }

    public String getCheckIn() {
        return checkIn;
    }

    public String getCheckOut() {
        return checkOut;
    }

    public String getDuration() {
        return duration;
    }

    public String getStatus() {
        return status;
    }

    public String getDiscount() {
        return discount;
    }

    public String getDiscountedHourlyRate() {
        return discountedHourlyRate;
    }

    public String getCurrentCost() {
        return currentCost;
    }

    public String getVehicleType() {
        return vehicleType;
    }
}