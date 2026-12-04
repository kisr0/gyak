package Controller;

import Model.Company;
import Model.ParkingRecord;
import database.Database;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SearchController {

    @FXML
    private TextField searchField;

    @FXML
    private TableView<ParkingRecord> parkingTable;

    @FXML
    private TableColumn<ParkingRecord, String> plateColumn;

    @FXML
    private TableColumn<ParkingRecord, String> nationalityColumn;

    @FXML
    private TableColumn<ParkingRecord, String> colorColumn;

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

    private Timeline refreshTimeline;

    private final ObservableList<ParkingRecord> masterData =
            FXCollections.observableArrayList();

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    @FXML
    public void initialize() {

        plateColumn.setCellValueFactory(
                new PropertyValueFactory<>("licensePlate")
        );

        nationalityColumn.setCellValueFactory(
                new PropertyValueFactory<>("nationality")
        );

        colorColumn.setCellValueFactory(
                new PropertyValueFactory<>("color")
        );

        checkInColumn.setCellValueFactory(
                new PropertyValueFactory<>("checkIn")
        );

        checkOutColumn.setCellValueFactory(
                new PropertyValueFactory<>("checkOut")
        );

        durationColumn.setCellValueFactory(
                new PropertyValueFactory<>("duration")
        );

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status")
        );

        discountColumn.setCellValueFactory(
                new PropertyValueFactory<>("discount")
        );

        discountedHourlyRateColumn.setCellValueFactory(
                new PropertyValueFactory<>("discountedHourlyRate")
        );

        currentCostColumn.setCellValueFactory(
                new PropertyValueFactory<>("currentCost")
        );

        FilteredList<ParkingRecord> filteredData =
                new FilteredList<>(masterData, p -> true);

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    String filter = newValue == null
                            ? ""
                            : newValue.trim().toLowerCase();

                    filteredData.setPredicate(record -> {

                        if (filter.isEmpty()) {
                            return true;
                        }

                        return record.getLicensePlate()
                                .toLowerCase()
                                .contains(filter)
                                || record.getNationality()
                                .toLowerCase()
                                .contains(filter);
                    });
                }
        );

        parkingTable.setItems(filteredData);

        refreshTimeline = new Timeline(
                new KeyFrame(
                        javafx.util.Duration.seconds(30),
                        event -> loadParkingData()
                )
        );

        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
    }

    public void setCompany(Company company) {

        this.company = company;

        loadParkingData();
    }

    // KEDVEZMÉNY LEKÉRÉSE
    private double getDiscountForPlate(String plate) {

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

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0;
    }

    // PARKOLÁSI DÍJ SZÁMÍTÁSA
    private double calculateCost(
            LocalDateTime checkIn,
            LocalDateTime checkOut,
            double hourlyRate
    ) {

        long minutes = Duration.between(
                checkIn,
                checkOut
        ).toMinutes();

        // Az első 60 perc ingyenes.
        if (minutes <= 60) {
            return 0;
        }

        long paidMinutes = minutes - 60;

        // Minden megkezdett óra fizetős.
        long paidHours = (long) Math.ceil(
                paidMinutes / 60.0
        );

        return paidHours * hourlyRate;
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

                    String plate =
                            rs.getString("licenseplate");

                    String nationality =
                            rs.getString("nationality");

                    String color =
                            rs.getString("licenseplate_color");

                    String checkInRaw =
                            rs.getString("check_in");

                    String checkOutRaw =
                            rs.getString("check_out");

                    double originalPrice =
                            company.getPricePHour();

                    double discount =
                            rs.getDouble("discount_amount");

                    boolean disabled =
                            rs.getInt("is_disabled") == 1;

                    boolean employee =
                            rs.getInt("is_employee") == 1;

                    // Mozgáskorlátozott vagy dolgozó esetén 100%.
                    double validDiscount;

                    if (disabled || employee) {

                        validDiscount = originalPrice;

                    } else {

                        validDiscount = Math.min(
                                Math.max(0, discount),
                                Math.max(0, originalPrice)
                        );
                    }

                    double discountedRate =
                            Math.max(0, originalPrice - validDiscount);

                    LocalDateTime checkIn =
                            Timestamp.valueOf(checkInRaw)
                                    .toLocalDateTime();

                    LocalDateTime checkOut;

                    boolean isInside = checkOutRaw == null
                            || checkOutRaw.isBlank();

                    if (isInside) {
                        checkOut = LocalDateTime.now();
                    } else {
                        checkOut = Timestamp.valueOf(checkOutRaw)
                                .toLocalDateTime();
                    }

                    String formattedCheckIn =
                            checkIn.format(DISPLAY_FORMAT);

                    String formattedCheckOut = isInside
                            ? "-"
                            : checkOut.format(DISPLAY_FORMAT);

                    String durationText =
                            formatDuration(checkIn, checkOut);

                    String status = isInside
                            ? "Bent"
                            : "Kihajtott";

                    double currentCost = calculateCost(
                            checkIn,
                            checkOut,
                            discountedRate
                    );

                    double discountPercentage =
                            originalPrice > 0
                                    ? validDiscount / originalPrice * 100
                                    : 0;

                    String discountText = String.format(
                            "%.0f Ft (%.1f%%)",
                            validDiscount,
                            discountPercentage
                    );

                    String discountedRateText = String.format(
                            "%.0f Ft / óra",
                            discountedRate
                    );

                    String currentCostText = isInside
                            ? String.format("%.0f Ft", currentCost)
                            : "-";

                    ParkingRecord record = new ParkingRecord(
                            plate,
                            nationality,
                            color,
                            formattedCheckIn,
                            formattedCheckOut,
                            durationText,
                            status,
                            discountText,
                            discountedRateText,
                            currentCostText
                    );

                    masterData.add(record);
                }
            }

        } catch (SQLException | IllegalArgumentException e) {

            e.printStackTrace();

            showAlert(
                    "Adatbázishiba",
                    "Nem sikerült betölteni a parkolási adatokat:\n"
                            + e.getMessage()
            );
        }
    }

    // KIHajtás kezelése
    @FXML
    private void handleCheckOut() {

        ParkingRecord selected =
                parkingTable.getSelectionModel().getSelectedItem();

        if (selected == null) {

            showAlert(
                    "Figyelem",
                    "Először válassz ki egy autót a táblázatból!"
            );

            return;
        }

        if (company == null) {
            return;
        }

        String plate = selected.getLicensePlate();

        String checkInText = selected.getCheckIn();

        LocalDateTime checkIn;

        try {

            checkIn = LocalDateTime.parse(
                    checkInText,
                    DISPLAY_FORMAT
            );

        } catch (Exception e) {

            showAlert(
                    "Hiba",
                    "Nem sikerült beolvasni az érkezési időt!"
            );

            return;
        }

        LocalDateTime checkOut = LocalDateTime.now();

        double originalPrice = company.getPricePHour();

        double discount = getDiscountForPlate(plate);

        double discountedRate = Math.max(
                0,
                originalPrice - Math.min(
                        Math.max(0, discount),
                        Math.max(0, originalPrice)
                )
        );

        double cost = calculateCost(
                checkIn,
                checkOut,
                discountedRate
        );

        String sql = """
                UPDATE parking
                SET check_out = ?
                WHERE company_id = ?
                AND car_id = (
                    SELECT id
                    FROM cars
                    WHERE UPPER(licenseplate) = UPPER(?)
                )
                AND check_out IS NULL
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(
                    1,
                    Timestamp.valueOf(checkOut).toString()
            );

            statement.setInt(2, company.getId());
            statement.setString(3, plate);

            int updated = statement.executeUpdate();

            if (updated > 0) {

                loadParkingData();

                showAlert(
                        "Sikeres kihajtás",
                        "Rendszám: " + plate
                                + "\nParkolási díj: "
                                + String.format("%.0f Ft", cost)
                );

            } else {

                showAlert(
                        "Hiba",
                        "Nem sikerült lezárni a parkolást."
                );
            }

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    "Adatbázishiba",
                    e.getMessage()
            );
        }
    }

    // PARKOLÁSI IDŐ FORMÁZÁSA
    private String formatDuration(
            LocalDateTime start,
            LocalDateTime end
    ) {

        long minutes = Duration.between(
                start,
                end
        ).toMinutes();

        long days = minutes / 1440;
        long hours = (minutes % 1440) / 60;
        long remainingMinutes = minutes % 60;

        if (days > 0) {

            return days + " nap "
                    + hours + " óra "
                    + remainingMinutes + " perc";
        }

        return hours + " óra "
                + remainingMinutes + " perc";
    }

    // ÜZENETEK
    private void showAlert(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }

    // ABLAK BEZÁRÁSA
    @FXML
    private void closeWindow() {

        if (refreshTimeline != null) {
            refreshTimeline.stop();
        }

        parkingTable.getScene()
                .getWindow()
                .hide();
    }
}
