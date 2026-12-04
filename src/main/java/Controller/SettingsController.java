package Controller;

import Model.Company;
import database.Database;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class SettingsController {

    @FXML
    private TextField priceField;

    @FXML
    private TextField parkingSpaceField;

    @FXML
    private TextField disabilitySpaceField;

    @FXML
    private DatePicker actionStartDatePicker;

    @FXML
    private TextField actionStartTimeField;

    @FXML
    private DatePicker actionEndDatePicker;

    @FXML
    private TextField actionEndTimeField;

    @FXML
    private TextField actionPriceField;

    private Company company;

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    public void setCompany(Company company) {

        this.company = company;

        priceField.setText(String.valueOf(company.getPricePHour()));

        parkingSpaceField.setText(
                String.valueOf(company.getParkingspaceNum())
        );

        disabilitySpaceField.setText(
                String.valueOf(company.getDisabilityPspaceNum())
        );

        loadActionSettings();
    }

    private void loadActionSettings() {

        String sql = """
                SELECT action_start, action_end, action_price
                FROM Companies
                WHERE id = ?
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    String start = result.getString("action_start");
                    String end = result.getString("action_end");

                    double actionPrice = result.getDouble("action_price");
                    boolean hasPrice = !result.wasNull();

                    if (start != null && end != null && hasPrice) {

                        LocalDateTime startDateTime =
                                LocalDateTime.parse(start);

                        LocalDateTime endDateTime =
                                LocalDateTime.parse(end);

                        actionStartDatePicker.setValue(
                                startDateTime.toLocalDate()
                        );

                        actionStartTimeField.setText(
                                startDateTime.format(TIME_FORMAT)
                        );

                        actionEndDatePicker.setValue(
                                endDateTime.toLocalDate()
                        );

                        actionEndTimeField.setText(
                                endDateTime.format(TIME_FORMAT)
                        );

                        actionPriceField.setText(
                                String.valueOf(actionPrice)
                        );
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Hiba", "Az akciós beállítások betöltése nem sikerült!");
        }
    }

    @FXML
    private void clearAction() {

        actionStartDatePicker.setValue(null);
        actionStartTimeField.clear();

        actionEndDatePicker.setValue(null);
        actionEndTimeField.clear();

        actionPriceField.clear();
    }

    @FXML
    private void saveSettings() {

        try {

            double price = Double.parseDouble(
                    priceField.getText().trim().replace(",", ".")
            );

            int parkingSpaces = Integer.parseInt(
                    parkingSpaceField.getText().trim()
            );

            int disabilitySpaces = Integer.parseInt(
                    disabilitySpaceField.getText().trim()
            );

            if (!Double.isFinite(price) || price < 0) {
                showAlert("Hiba", "Az óradíj nem lehet negatív!");
                return;
            }

            if (parkingSpaces <= 0) {
                showAlert("Hiba", "Legalább egy parkolóhelynek lennie kell!");
                return;
            }

            if (disabilitySpaces < 0) {
                showAlert("Hiba", "A mozgáskorlátozott helyek száma nem lehet negatív!");
                return;
            }

            if (disabilitySpaces > parkingSpaces) {
                showAlert("Hiba",
                        "A mozgáskorlátozott helyek száma nem lehet több az összes parkolóhelynél!");
                return;
            }

            LocalDateTime actionStart = null;
            LocalDateTime actionEnd = null;
            Double actionPrice = null;

            boolean actionEmpty =
                    actionStartDatePicker.getValue() == null
                            && actionStartTimeField.getText().isBlank()
                            && actionEndDatePicker.getValue() == null
                            && actionEndTimeField.getText().isBlank()
                            && actionPriceField.getText().isBlank();

            if (!actionEmpty) {

                if (actionStartDatePicker.getValue() == null
                        || actionEndDatePicker.getValue() == null
                        || actionStartTimeField.getText().isBlank()
                        || actionEndTimeField.getText().isBlank()
                        || actionPriceField.getText().isBlank()) {

                    showAlert("Hiba",
                            "Az akció minden mezőjét ki kell tölteni!");
                    return;
                }

                LocalDate startDate = actionStartDatePicker.getValue();
                LocalDate endDate = actionEndDatePicker.getValue();

                LocalTime startTime = LocalTime.parse(
                        actionStartTimeField.getText().trim(),
                        TIME_FORMAT
                );

                LocalTime endTime = LocalTime.parse(
                        actionEndTimeField.getText().trim(),
                        TIME_FORMAT
                );

                actionStart = LocalDateTime.of(startDate, startTime);
                actionEnd = LocalDateTime.of(endDate, endTime);

                actionPrice = Double.parseDouble(
                        actionPriceField.getText().trim().replace(",", ".")
                );

                if (actionEnd.isBefore(actionStart)
                        || actionEnd.isEqual(actionStart)) {

                    showAlert("Hiba",
                            "Az akció befejezése későbbi időpont legyen, mint a kezdete!");
                    return;
                }

                if (!Double.isFinite(actionPrice) || actionPrice < 0) {
                    showAlert("Hiba",
                            "Az akciós óradíj nem lehet negatív!");
                    return;
                }
            }

            try (Connection connection = Database.connect()) {

                String countSql = """
                        SELECT COUNT(*)
                        FROM parking
                        WHERE company_id = ?
                        AND check_out IS NULL
                        """;

                try (PreparedStatement countStatement =
                             connection.prepareStatement(countSql)) {

                    countStatement.setInt(1, company.getId());

                    try (ResultSet result = countStatement.executeQuery()) {

                        if (result.next()) {

                            int occupied = result.getInt(1);

                            if (parkingSpaces < occupied) {
                                showAlert("Hiba",
                                        "Az összes parkolóhely száma nem lehet kevesebb, mint az aktuálisan parkoló járművek száma!");
                                return;
                            }
                        }
                    }
                }

                String sql = """
                        UPDATE Companies
                        SET price_p_hour = ?,
                            parkingspace_num = ?,
                            disabilityPspace_num = ?,
                            action_start = ?,
                            action_end = ?,
                            action_price = ?
                        WHERE id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setDouble(1, price);
                    statement.setInt(2, parkingSpaces);
                    statement.setInt(3, disabilitySpaces);

                    if (actionEmpty) {
                        statement.setNull(4, java.sql.Types.VARCHAR);
                        statement.setNull(5, java.sql.Types.VARCHAR);
                        statement.setNull(6, java.sql.Types.REAL);
                    } else {
                        statement.setString(4, actionStart.toString());
                        statement.setString(5, actionEnd.toString());
                        statement.setDouble(6, actionPrice);
                    }

                    statement.setInt(7, company.getId());

                    statement.executeUpdate();
                }
            }

            company.setPricePHour(price);
            company.setParkingspaceNum(parkingSpaces);
            company.setDisabilityPspaceNum(disabilitySpaces);

            showAlert("Sikeres mentés",
                    "A parkoló beállításai sikeresen módosultak!");

            Stage stage = (Stage) priceField.getScene().getWindow();
            stage.close();

        } catch (NumberFormatException e) {

            showAlert("Hiba",
                    "Kérlek, minden mezőbe érvényes számot írj!");

        } catch (java.time.format.DateTimeParseException e) {

            showAlert("Hiba",
                    "Az időpontot HH:mm formátumban add meg! Például: 23:00");

        } catch (SQLException e) {

            e.printStackTrace();
            showAlert("Adatbázishiba", e.getMessage());
        }
    }

    private void showAlert(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
