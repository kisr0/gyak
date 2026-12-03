package Controller;

import Model.Company;
import database.Database;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DiscountController {

    @FXML
    private TextField licensePlateField;

    @FXML
    private TextField discountField;

    @FXML
    private Label originalPriceLabel;

    @FXML
    private Label discountedPriceLabel;

    private Company company;
    private int carId = -1;

    public void setCompany(Company company) {
        this.company = company;

        originalPriceLabel.setText(
                company.getPricePHour() + " Ft / óra"
        );

        discountedPriceLabel.setText(
                company.getPricePHour() + " Ft / óra"
        );
    }

    @FXML
    private void searchCar() {

        String plate = licensePlateField.getText().trim();

        if (plate.isEmpty()) {
            showAlert("Hiba", "Írd be a rendszámot!");
            return;
        }

        String sql = """
                SELECT id
                FROM cars
                WHERE UPPER(licenseplate) = UPPER(?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, plate);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    carId = result.getInt("id");

                    loadDiscount();
                    calculateDiscount();

                } else {

                    carId = -1;
                    discountField.clear();

                    discountedPriceLabel.setText(
                            company.getPricePHour() + " Ft / óra"
                    );

                    showAlert(
                            "Nincs találat",
                            "Ez a rendszám még nincs nyilvántartva!"
                    );
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Adatbázishiba", e.getMessage());
        }
    }

    private void loadDiscount() {

        String sql = """
                SELECT discount_percent
                FROM car_discounts
                WHERE company_id = ?
                AND car_id = ?
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());
            statement.setInt(2, carId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    discountField.setText(
                            String.valueOf(
                                    result.getDouble("discount_percent")
                            )
                    );

                } else {

                    discountField.clear();
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Adatbázishiba", e.getMessage());
        }
    }

    @FXML
    private void calculateDiscount() {

        if (company == null) {
            return;
        }

        try {

            String value = discountField.getText().trim();

            double discount = value.isEmpty()
                    ? 0
                    : Double.parseDouble(value.replace(",", "."));

            if (discount < 0 || discount > 100) {
                discountedPriceLabel.setText("Érvénytelen érték");
                return;
            }

            double originalPrice = company.getPricePHour();

            double newPrice =
                    originalPrice * (100 - discount) / 100;

            discountedPriceLabel.setText(
                    String.format("%.2f Ft / óra", newPrice)
            );

        } catch (NumberFormatException e) {

            discountedPriceLabel.setText("Érvénytelen érték");
        }
    }

    @FXML
    private void saveDiscount() {

        if (carId == -1) {
            showAlert("Hiba", "Először keress meg egy rendszámot!");
            return;
        }

        try {

            double discount = Double.parseDouble(
                    discountField.getText().trim().replace(",", ".")
            );

            if (discount < 0 || discount > 100) {
                showAlert(
                        "Hiba",
                        "A kedvezmény 0 és 100 százalék között lehet!"
                );
                return;
            }

            String sql = """
                    INSERT INTO car_discounts
                    (company_id, car_id, discount_percent)
                    VALUES (?, ?, ?)
                    ON CONFLICT(company_id, car_id)
                    DO UPDATE SET discount_percent = excluded.discount_percent
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, company.getId());
                statement.setInt(2, carId);
                statement.setDouble(3, discount);

                statement.executeUpdate();

                showAlert(
                        "Siker",
                        "A kedvezmény sikeresen mentve!"
                );
            }

        } catch (NumberFormatException e) {

            showAlert("Hiba", "Adj meg egy érvényes százalékot!");

        } catch (SQLException e) {

            e.printStackTrace();
            showAlert("Adatbázishiba", e.getMessage());
        }
    }

    @FXML
    private void deleteDiscount() {

        if (carId == -1) {
            showAlert("Hiba", "Először keress meg egy rendszámot!");
            return;
        }

        String sql = """
                DELETE FROM car_discounts
                WHERE company_id = ?
                AND car_id = ?
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());
            statement.setInt(2, carId);

            int deleted = statement.executeUpdate();

            discountField.clear();
            calculateDiscount();

            showAlert(
                    "Kedvezmény törlése",
                    deleted > 0
                            ? "A kedvezmény törölve!"
                            : "Ehhez az autóhoz nem volt kedvezmény."
            );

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
