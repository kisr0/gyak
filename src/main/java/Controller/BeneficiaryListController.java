package Controller;

import Model.Company;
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

public class BeneficiaryListController {

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> eligibilityFilter;

    @FXML
    private TableView<BeneficiaryRecord> beneficiaryTable;

    @FXML
    private TableColumn<BeneficiaryRecord, String> nameColumn;

    @FXML
    private TableColumn<BeneficiaryRecord, String> plateColumn;

    @FXML
    private TableColumn<BeneficiaryRecord, String> discountedRateColumn;

    @FXML
    private TableColumn<BeneficiaryRecord, String> currentCostColumn;

    @FXML
    private TableColumn<BeneficiaryRecord, String> eligibilityColumn;

    private Company company;

    private Timeline autoRefresh;

    private final ObservableList<BeneficiaryRecord> masterData =
            FXCollections.observableArrayList();

    private FilteredList<BeneficiaryRecord> filteredData;

    private static final String ALL = "Mindenki";
    private static final String EMPLOYEE = "Dolgozó";
    private static final String DISABLED = "Mozgáskorlátozott";

    @FXML
    public void initialize() {

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("name"));

        plateColumn.setCellValueFactory(
                new PropertyValueFactory<>("plate"));

        discountedRateColumn.setCellValueFactory(
                new PropertyValueFactory<>("discountedRate"));

        currentCostColumn.setCellValueFactory(
                new PropertyValueFactory<>("currentCost"));

        eligibilityColumn.setCellValueFactory(
                new PropertyValueFactory<>("eligibility"));

        // Jogosultsági szűrő feltöltése.
        eligibilityFilter.setItems(
                FXCollections.observableArrayList(
                        ALL,
                        EMPLOYEE,
                        DISABLED
                )
        );

        eligibilityFilter.setValue(ALL);

        filteredData = new FilteredList<>(masterData, record -> true);

        beneficiaryTable.setItems(filteredData);

        // Enterrel is lehessen keresni.
        searchField.setOnAction(event -> searchBeneficiaries());

        // Automatikus frissítés 30 másodpercenként.
        autoRefresh = new Timeline(
                new KeyFrame(
                        javafx.util.Duration.seconds(30),
                        event -> loadBeneficiaries()
                )
        );

        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
    }

    public void setCompany(Company company) {
        this.company = company;
        loadBeneficiaries();
    }

    // ADATOK BETÖLTÉSE
    private void loadBeneficiaries() {

        if (company == null) {
            return;
        }

        masterData.clear();

        String sql = """
                SELECT
                    cd.person_name,
                    cd.plate_number,
                    cd.is_disabled,
                    cd.is_employee,

                    (
                        SELECT p.check_in
                        FROM parking p
                        JOIN cars c ON c.id = p.car_id
                        WHERE p.company_id = cd.company_id
                        AND UPPER(c.licenseplate) = UPPER(cd.plate_number)
                        AND p.check_out IS NULL
                        ORDER BY p.check_in DESC
                        LIMIT 1
                    ) AS active_check_in

                FROM car_discounts cd

                WHERE cd.company_id = ?
                AND (
                    cd.is_disabled = 1
                    OR cd.is_employee = 1
                )

                ORDER BY COALESCE(cd.person_name, cd.plate_number)
                COLLATE NOCASE
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {

                    String name = rs.getString("person_name");
                    String plate = rs.getString("plate_number");

                    boolean disabled =
                            rs.getInt("is_disabled") == 1;

                    boolean employee =
                            rs.getInt("is_employee") == 1;

                    if (name == null || name.isBlank()) {
                        name = "Nincs megadva";
                    }

                    String eligibility;

                    if (disabled && employee) {
                        eligibility = "Dolgozó és mozgáskorlátozott";
                    } else if (disabled) {
                        eligibility = "Mozgáskorlátozott";
                    } else {
                        eligibility = "Dolgozó";
                    }

                    // Mindkét jogosultság 100%-os kedvezményt ad.
                    double discountedRate = 0;

                    String discountedRateText =
                            String.format("%.2f Ft / óra", discountedRate);

                    String activeCheckIn =
                            rs.getString("active_check_in");

                    String currentCostText = "-";

                    // Csak aktív parkolásnál számolunk fizetendő összeget.
                    if (activeCheckIn != null && !activeCheckIn.isBlank()) {

                        LocalDateTime checkInTime =
                                parseDateTime(activeCheckIn);

                        long minutes = Math.max(
                                0,
                                Duration.between(
                                        checkInTime,
                                        LocalDateTime.now()
                                ).toMinutes()
                        );

                        double cost = calculateCost(
                                minutes,
                                discountedRate
                        );

                        currentCostText =
                                String.format("%.0f Ft", cost);
                    }

                    masterData.add(new BeneficiaryRecord(
                            name,
                            plate,
                            discountedRateText,
                            currentCostText,
                            eligibility,
                            disabled,
                            employee
                    ));
                }
            }

            // A korábban beállított keresési feltételek maradjanak érvényben.
            searchBeneficiaries();

        } catch (SQLException | RuntimeException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Adatbázishiba",
                    "Nem sikerült betölteni a kedvezményezetteket:\n"
                            + e.getMessage()
            );
        }
    }

    // NÉV ÉS JOGOSULTSÁG SZERINTI KERESÉS
    @FXML
    private void searchBeneficiaries() {

        if (filteredData == null) {
            return;
        }

        String nameFilter = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase();

        String selectedEligibility = eligibilityFilter.getValue();

        filteredData.setPredicate(record -> {

            boolean matchesName =
                    nameFilter.isEmpty()
                            || record.getName().toLowerCase().contains(nameFilter);

            boolean matchesEligibility =
                    selectedEligibility == null
                            || ALL.equals(selectedEligibility)
                            || (EMPLOYEE.equals(selectedEligibility)
                            && record.isEmployee())
                            || (DISABLED.equals(selectedEligibility)
                            && record.isDisabled());

            return matchesName && matchesEligibility;
        });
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

    // TÁBLÁZAT ADATMODELLJE
    public static class BeneficiaryRecord {

        private final String name;
        private final String plate;
        private final String discountedRate;
        private final String currentCost;
        private final String eligibility;
        private final boolean disabled;
        private final boolean employee;

        public BeneficiaryRecord(
                String name,
                String plate,
                String discountedRate,
                String currentCost,
                String eligibility,
                boolean disabled,
                boolean employee) {

            this.name = name;
            this.plate = plate;
            this.discountedRate = discountedRate;
            this.currentCost = currentCost;
            this.eligibility = eligibility;
            this.disabled = disabled;
            this.employee = employee;
        }

        public String getName() {
            return name;
        }

        public String getPlate() {
            return plate;
        }

        public String getDiscountedRate() {
            return discountedRate;
        }

        public String getCurrentCost() {
            return currentCost;
        }

        public String getEligibility() {
            return eligibility;
        }

        public boolean isDisabled() {
            return disabled;
        }

        public boolean isEmployee() {
            return employee;
        }
    }
}
