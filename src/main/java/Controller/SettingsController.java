package Controller;

import Model.Company;
import database.Database;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SettingsController {

    @FXML
    private TextField priceField;

    @FXML
    private TextField parkingSpaceField;

    @FXML
    private TextField disabilitySpaceField;

    private Company company;

    public void setCompany(Company company) {

        this.company = company;

        priceField.setText(
                String.valueOf(company.getPricePHour())
        );

        parkingSpaceField.setText(
                String.valueOf(company.getParkingspaceNum())
        );

        disabilitySpaceField.setText(
                String.valueOf(company.getDisabilityPspaceNum())
        );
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

            if (price < 0) {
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

            try (Connection connection = Database.connect()) {

                // Ellenőrizzük, hogy van-e ennyi szabad kapacitás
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
                                        "Az összes parkolóhely száma nem lehet kevesebb, mint az aktuálisan parkoló autók száma!");
                                return;
                            }
                        }
                    }
                }

                String sql = """
                        UPDATE Companies
                        SET price_p_hour = ?,
                            parkingspace_num = ?,
                            disabilityPspace_num = ?
                        WHERE id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setDouble(1, price);
                    statement.setInt(2, parkingSpaces);
                    statement.setInt(3, disabilitySpaces);
                    statement.setInt(4, company.getId());

                    statement.executeUpdate();
                }
            }

            // Company objektum frissítése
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
