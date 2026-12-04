package Controller;

import Model.Company;
import Model.ParkingRecord;
import Model.VehicleType;
import database.Database;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SearchController {

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> vehicleTypeFilter;

    @FXML
    private TableView<ParkingRecord> parkingTable;

    @FXML
    private TableColumn<ParkingRecord, String> plateColumn;

    @FXML
    private TableColumn<ParkingRecord, String> nationalityColumn;

    @FXML
    private TableColumn<ParkingRecord, String> colorColumn;

    @FXML
    private TableColumn<ParkingRecord, String> vehicleTypeColumn;

    @FXML
    private TableColumn<ParkingRecord, String> checkInColumn;

    @FXML
    private TableColumn<ParkingRecord, String> checkOutColumn;

    @FXML
    private TableColumn<ParkingRecord, String> durationColumn;

    @FXML
    private TableColumn<ParkingRecord, String> statusColumn;

    @FXML
    private TableColumn<ParkingRecord, String> discountColumn;

    @FXML
    private TableColumn<ParkingRecord, String> discountedHourlyRateColumn;

    @FXML
    private TableColumn<ParkingRecord, String> currentCostColumn;

    private Company company;
    private Timeline autoRefresh;

    private final ObservableList<ParkingRecord> masterData =
            FXCollections.observableArrayList();

    private FilteredList<ParkingRecord> filteredData;

    private static final String ALL_TYPES = "Minden típus";

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    @FXML
    public void initialize() {

        plateColumn.setCellValueFactory(
                new PropertyValueFactory<>("licensePlate"));

        nationalityColumn.setCellValueFactory(
                new PropertyValueFactory<>("nationality"));

        colorColumn.setCellValueFactory(
                new PropertyValueFactory<>("color"));

        vehicleTypeColumn.setCellValueFactory(
                new PropertyValueFactory<>("vehicleType"));

        checkInColumn.setCellValueFactory(
                new PropertyValueFactory<>("checkIn"));

        checkOutColumn.setCellValueFactory(
                new PropertyValueFactory<>("checkOut"));

        durationColumn.setCellValueFactory(
                new PropertyValueFactory<>("duration"));

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status"));

        discountColumn.setCellValueFactory(
                new PropertyValueFactory<>("discount"));

        discountedHourlyRateColumn.setCellValueFactory(
                new PropertyValueFactory<>("discountedHourlyRate"));

        currentCostColumn.setCellValueFactory(
                new PropertyValueFactory<>("currentCost"));

        // Járműtípusok feltöltése az enum alapján.
        ObservableList<String> vehicleTypes =
                FXCollections.observableArrayList();

        vehicleTypes.add(ALL_TYPES);

        for (VehicleType type : VehicleType.values()) {
            vehicleTypes.add(type.getLabel());
        }

        vehicleTypeFilter.setItems(vehicleTypes);
        vehicleTypeFilter.setValue(ALL_TYPES);

        // Szűrhető lista létrehozása.
        filteredData = new FilteredList<>(masterData, p -> true);

        parkingTable.setItems(filteredData);

        // Enter megnyomásával is lehessen keresni.
        searchField.setOnAction(event -> searchVehicles());

        // Automatikus frissítés 30 másodpercenként.
        autoRefresh = new Timeline(
                new KeyFrame(
                        javafx.util.Duration.seconds(30),
                        e -> loadParkingData()
                )
        );

        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
    }

    public void setCompany(Company company) {
        this.company = company;
        loadParkingData();
    }

    // KERESÉS ÉS SZŰRÉS
    @FXML
    private void searchVehicles() {

        String plateFilter = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase();

        String selectedType = vehicleTypeFilter.getValue();

        filteredData.setPredicate(record -> {

            boolean matchesPlate =
                    plateFilter.isEmpty()
                            || record.getLicensePlate()
                            .toLowerCase()
                            .contains(plateFilter);

            boolean matchesType =
                    selectedType == null
                            || ALL_TYPES.equals(selectedType)
                            || record.getVehicleType()
                            .equalsIgnoreCase(selectedType);

            return matchesPlate && matchesType;
        });
    }

    // KIHajtás kezelése
    @FXML
    private void handleCheckOut() {

        ParkingRecord selected =
                parkingTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Nincs kijelölve jármű",
                    "Kattints egy sorra a táblázatban a kihajtatáshoz!"
            );
            return;
        }

        if (company == null) {
            return;
        }

        if (!"Bent parkol".equals(selected.getStatus())) {
            showAlert(
                    Alert.AlertType.INFORMATION,
                    "Már kihajtott",
                    "Ez a jármű már korábban kihajtott."
            );
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        try {

            LocalDateTime checkInTime =
                    LocalDateTime.parse(
                            selected.getCheckIn(),
                            DISPLAY_FORMAT
                    );

            long minutes = Math.max(
                    0,
                    Duration.between(checkInTime, now).toMinutes()
            );

            double originalPrice = company.getPricePHour();

            double discount = getDiscountForPlate(
                    selected.getLicensePlate()
            );

            double validDiscount = Math.min(
                    Math.max(0, discount),
                    Math.max(0, originalPrice)
            );

            double discountedPrice = Math.max(
                    0,
                    originalPrice - validDiscount
            );

            double cost = calculateCost(minutes, discountedPrice);

            String sql = """
                    UPDATE parking
                    SET check_out = ?
                    WHERE company_id = ?
                    AND check_out IS NULL
                    AND car_id = (
                        SELECT id
                        FROM cars
                        WHERE UPPER(licenseplate) = UPPER(?)
                        AND nationality = ?
                        LIMIT 1
                    )
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, now.toString());
                statement.setInt(2, company.getId());
                statement.setString(3, selected.getLicensePlate());
                statement.setString(4, selected.getNationality());

                int updated = statement.executeUpdate();

                if (updated > 0) {

                    loadParkingData();

                    double percentage = originalPrice > 0
                            ? validDiscount / originalPrice * 100
                            : 0;

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Sikeres kihajtás",
                            "Rendszám: " + selected.getLicensePlate() + "\n"
                                    + "Bent töltött idő: "
                                    + formatDuration(Duration.ofMinutes(minutes)) + "\n"
                                    + "Eredeti óradíj: "
                                    + originalPrice + " Ft\n"
                                    + "Kedvezmény: "
                                    + validDiscount + " Ft ("
                                    + String.format("%.2f", percentage) + "%)\n"
                                    + "Kedvezményes óradíj: "
                                    + discountedPrice + " Ft\n"
                                    + "Fizetendő díj: "
                                    + Math.round(cost) + " Ft"
                    );

                } else {

                    showAlert(
                            Alert.AlertType.WARNING,
                            "Sikertelen kihajtás",
                            "Nem sikerült megtalálni az aktív parkolást."
                    );
                }
            }

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Adatbázishiba",
                    e.getMessage()
            );
        }
    }

    // KEDVEZMÉNY LEKÉRÉSE
    private double getDiscountForPlate(String plate)
            throws SQLException {

        String sql = """
                SELECT discount_amount, is_disabled, is_employee
                FROM car_discounts
                WHERE company_id = ?
                AND UPPER(plate_number) = UPPER(?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());
            statement.setString(2, plate);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {

                    boolean disabled =
                            rs.getInt("is_disabled") == 1;

                    boolean employee =
                            rs.getInt("is_employee") == 1;

                    // Bármelyik jelölés 100%-os kedvezményt jelent.
                    if (disabled || employee) {
                        return company.getPricePHour();
                    }

                    return rs.getDouble("discount_amount");
                }
            }
        }

        return 0;
    }

    // PARKOLÁSI DÍJ SZÁMÍTÁSA
    private double calculateCost(long minutes, double pricePerHour) {

        if (minutes <= 60) {
            return 0;
        }

        long extraMinutes = minutes - 60;

        long billableHours =
                (long) Math.ceil(extraMinutes / 60.0);

        return billableHours * pricePerHour;
    }

    // PARKOLÁSI ADATOK BETÖLTÉSE
    private void loadParkingData() {

        if (company == null) {
            return;
        }

        masterData.clear();

        String sql = """
                SELECT
                    c.licenseplate,
                    c.nationality,
                    c.licenseplate_color,
                    c.vehicle_type,
                    p.check_in,
                    p.check_out,
                    COALESCE(cd.discount_amount, 0) AS discount_amount,
                    COALESCE(cd.is_disabled, 0) AS is_disabled,
                    COALESCE(cd.is_employee, 0) AS is_employee

                FROM parking p

                JOIN cars c ON p.car_id = c.id

                LEFT JOIN car_discounts cd
                    ON cd.company_id = p.company_id
                    AND UPPER(cd.plate_number) = UPPER(c.licenseplate)

                WHERE p.company_id = ?

                ORDER BY p.check_in DESC
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {

                    String plate = rs.getString("licenseplate");
                    String nationality = rs.getString("nationality");
                    String color = rs.getString("licenseplate_color");

                    String vehicleType = VehicleType.fromDb(
                            rs.getString("vehicle_type")
                    ).getLabel();

                    String checkInRaw = rs.getString("check_in");
                    String checkOutRaw = rs.getString("check_out");

                    double discount =
                            rs.getDouble("discount_amount");

                    boolean disabled =
                            rs.getInt("is_disabled") == 1;

                    boolean employee =
                            rs.getInt("is_employee") == 1;

                    LocalDateTime checkInTime =
                            parseDateTime(checkInRaw);

                    boolean isParked =
                            checkOutRaw == null || checkOutRaw.isBlank();

                    LocalDateTime endTime = isParked
                            ? LocalDateTime.now()
                            : parseDateTime(checkOutRaw);

                    long minutes = Math.max(
                            0,
                            Duration.between(checkInTime, endTime).toMinutes()
                    );

                    String checkInFormatted =
                            checkInTime.format(DISPLAY_FORMAT);

                    String checkOutFormatted = isParked
                            ? "-"
                            : endTime.format(DISPLAY_FORMAT);

                    String durationText = formatDuration(
                            Duration.ofMinutes(minutes)
                    );

                    String status = isParked
                            ? "Bent parkol"
                            : "Kihajtott";

                    double originalPrice = company.getPricePHour();

                    // Mozgáskorlátozott vagy dolgozó: automatikus 100%.
                    double validDiscount;

                    if (disabled || employee) {
                        validDiscount = originalPrice;
                    } else {
                        validDiscount = Math.min(
                                Math.max(0, discount),
                                Math.max(0, originalPrice)
                        );
                    }

                    double discountedPrice =
                            Math.max(0, originalPrice - validDiscount);

                    double percentage = originalPrice > 0
                            ? validDiscount / originalPrice * 100
                            : 0;

                    double cost = calculateCost(
                            minutes,
                            discountedPrice
                    );

                    String discountText = String.format(
                            "%.0f Ft (%.2f%%)",
                            validDiscount,
                            percentage
                    );

                    String hourlyRateText = String.format(
                            "%.2f Ft",
                            discountedPrice
                    );

                    // A lezárt parkolások végleges díját
                    // jelenleg nem tároljuk külön az adatbázisban.
                    String costText = isParked
                            ? String.format("%.0f Ft", cost)
                            : "-";

                    masterData.add(new ParkingRecord(
                            plate,
                            nationality,
                            color,
                            checkInFormatted,
                            checkOutFormatted,
                            durationText,
                            status,
                            discountText,
                            hourlyRateText,
                            costText,
                            vehicleType
                    ));
                }
            }

        } catch (SQLException | IllegalArgumentException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Adatbázishiba",
                    "Nem sikerült betölteni a parkolási adatokat:\n"
                            + e.getMessage()
            );
        }
    }

    // DÁTUM BEOLVASÁSA
    private LocalDateTime parseDateTime(String value) {

        try {
            return LocalDateTime.parse(value);
        } catch (Exception e) {
            return LocalDateTime.parse(
                    value.replace(" ", "T")
            );
        }
    }

    // IDŐTARTAM FORMÁZÁSA
    private String formatDuration(Duration duration) {

        long totalMinutes = Math.max(0, duration.toMinutes());

        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;

        if (hours > 0) {
            return hours + " óra " + minutes + " perc";
        }

        return minutes + " perc";
    }

    // ÜZENETEK
    private void showAlert(
            Alert.AlertType type,
            String title,
            String content) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // ABLAK BEZÁRÁSA
    @FXML
    private void closeWindow() {

        if (autoRefresh != null) {
            autoRefresh.stop();
        }

        Stage stage = (Stage) searchField.getScene().getWindow();
        stage.close();
    }
}
