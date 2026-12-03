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

    public void setCompany(Company company) {
        this.company = company;

        originalPriceLabel.setText(
                company.getPricePHour() + " Ft / óra"
        );

        calculateDiscount();
    }

    @FXML
    private void searchCar() {

        String plate = licensePlateField.getText().trim().toUpperCase();

        if (plate.isEmpty()) {
            showAlert("Hiba", "Írd be a rendszámot!");
            return;
        }

        // Nem keresünk a cars táblában!
        // Közvetlenül a kedvezmények között keresünk.

        loadDiscount(plate);
    }

    private void loadDiscount(String plate) {

        String sql = """
                SELECT discount_amount
                FROM car_discounts
                WHERE company_id = ?
                AND UPPER(plate_number) = UPPER(?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());
            statement.setString(2, plate);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    discountField.setText(
                            String.valueOf(
                                    result.getDouble("discount_amount")
                            )
                    );

                } else {

                    discountField.clear();
                }
            }

            calculateDiscount();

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

            double originalPrice = company.getPricePHour();

            if (discount < 0 || discount > originalPrice) {
                discountedPriceLabel.setText("Érvénytelen érték");
                return;
            }

            double newPrice = originalPrice - discount;

            double percentage = originalPrice > 0
                    ? (discount / originalPrice) * 100
                    : 0;

            discountedPriceLabel.setText(
                    String.format(
                            "%.2f Ft / óra (%.2f%% kedvezmény)",
                            newPrice,
                            percentage
                    )
            );

        } catch (NumberFormatException e) {

            discountedPriceLabel.setText("Érvénytelen érték");
        }
    }

    @FXML
    private void saveDiscount() {

        if (company == null) {
            return;
        }

        String plate = licensePlateField.getText().trim().toUpperCase();

        if (plate.isEmpty()) {
            showAlert("Hiba", "Írd be a rendszámot!");
            return;
        }

        try {

            double discount = Double.parseDouble(
                    discountField.getText().trim().replace(",", ".")
            );

            double originalPrice = company.getPricePHour();

            if (discount < 0 || discount > originalPrice) {
                showAlert(
                        "Hiba",
                        "A kedvezmény nem lehet kisebb 0 Ft-nál vagy nagyobb az óradíjnál!"
                );
                return;
            }

            String sql = """
                    INSERT INTO car_discounts
                    (company_id, plate_number, discount_amount)
                    VALUES (?, ?, ?)
                    ON CONFLICT(company_id, plate_number)
                    DO UPDATE SET discount_amount = excluded.discount_amount
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, company.getId());
                statement.setString(2, plate);
                statement.setDouble(3, discount);

                statement.executeUpdate();

                showAlert(
                        "Siker",
                        "A kedvezmény sikeresen mentve!"
                );

                calculateDiscount();
            }

        } catch (NumberFormatException e) {

            showAlert("Hiba", "Adj meg egy érvényes Ft összeget!");

        } catch (SQLException e) {

            e.printStackTrace();
            showAlert("Adatbázishiba", e.getMessage());
        }
    }

    @FXML
    private void deleteDiscount() {

        String plate = licensePlateField.getText().trim().toUpperCase();

        if (plate.isEmpty()) {
            showAlert("Hiba", "Írd be a rendszámot!");
            return;
        }

        String sql = """
                DELETE FROM car_discounts
                WHERE company_id = ?
                AND UPPER(plate_number) = UPPER(?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());
            statement.setString(2, plate);

            int deleted = statement.executeUpdate();

            discountField.clear();
            calculateDiscount();

            showAlert(
                    "Kedvezmény törlése",
                    deleted > 0
                            ? "A kedvezmény törölve!"
                            : "Ehhez a rendszámhoz nem volt kedvezmény."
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
