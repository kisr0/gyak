package Controller;

import Model.Database;
import Model.Company;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SettingsController {

    @FXML
    private Label currentPriceLabel;

    @FXML
    private TextField priceField;

    private Company company;

    public void setCompany(Company company) {
        this.company = company;

        currentPriceLabel.setText(
                "Jelenlegi óradíj: " +
                        company.getPricePHour() + " Ft"
        );

        priceField.setText(
                String.valueOf(company.getPricePHour())
        );
    }

    @FXML
    private void savePrice() {

        try {
            double price = Double.parseDouble(
                    priceField.getText().trim().replace(",", ".")
            );

            if (price < 0) {
                showAlert("Hiba", "Az ár nem lehet negatív!");
                return;
            }

            String sql = """
                    UPDATE Companies
                    SET price_p_hour = ?
                    WHERE id = ?
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setDouble(1, price);
                statement.setInt(2, company.getId());

                statement.executeUpdate();
            }

            company.setPricePHour(price);

            showAlert("Sikeres mentés",
                    "Az új óradíj elmentve!");

            Stage stage = (Stage) priceField.getScene().getWindow();
            stage.close();

        } catch (NumberFormatException e) {
            showAlert("Hiba", "Érvényes összeget adj meg!");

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
