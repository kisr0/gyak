package Controller;

import Model.Company;
import database.Database;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DiscountController {

    @FXML
    private TextField licensePlateField;

    @FXML
    private TextField nameField;

    @FXML
    private TextField discountField;

    @FXML
    private CheckBox disabledCheckbox;

    @FXML
    private CheckBox employeeCheckbox;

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
    private void calculateDiscount() {

        if (company == null) {
            return;
        }

        double originalPrice = company.getPricePHour();

        // Mozgáskorlátozott vagy dolgozó: automatikus 100%
        if (disabledCheckbox.isSelected()
                || employeeCheckbox.isSelected()) {

            discountedPriceLabel.setText(
                    String.format(
                            "0 Ft / óra (100%% kedvezmény)"
                    )
            );

            discountField.setDisable(true);
            return;
        }

        discountField.setDisable(false);

        try {

            String value = discountField.getText().trim();

            double discount = value.isEmpty()
                    ? 0
                    : Double.parseDouble(value.replace(",", "."));

            if (discount < 0 || discount > originalPrice) {
                discountedPriceLabel.setText("Érvénytelen érték");
                return;
            }

            double newPrice = originalPrice - discount;

            double percentage = originalPrice > 0
                    ? discount / originalPrice * 100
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

        String plate = licensePlateField.getText()
                .trim().toUpperCase();

        String name = nameField.getText().trim();

        if (plate.isEmpty()) {
            showAlert("Hiba", "Írd be a rendszámot!");
            return;
        }

        boolean disabled = disabledCheckbox.isSelected();
        boolean employee = employeeCheckbox.isSelected();

        double originalPrice = company.getPricePHour();
        double discount;

        try {

            if (disabled || employee) {

                // Automatikus 100%-os kedvezmény
                discount = originalPrice;

            } else {

                String value = discountField.getText().trim();

                if (value.isEmpty()) {
                    discount = 0;
                } else {
                    discount = Double.parseDouble(
                            value.replace(",", ".")
                    );
                }

                if (discount < 0 || discount > originalPrice) {
                    showAlert(
                            "Hiba",
                            "A kedvezmény 0 Ft és az óradíj között lehet!"
                    );
                    return;
                }
            }

            String sql = """
                    INSERT INTO car_discounts
                    (company_id, plate_number, person_name,
                     discount_amount, is_disabled, is_employee)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON CONFLICT(company_id, plate_number)
                    DO UPDATE SET
                        person_name = excluded.person_name,
                        discount_amount = excluded.discount_amount,
                        is_disabled = excluded.is_disabled,
                        is_employee = excluded.is_employee
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, company.getId());
                statement.setString(2, plate);
                statement.setString(3, name);
                statement.setDouble(4, discount);
                statement.setInt(5, disabled ? 1 : 0);
                statement.setInt(6, employee ? 1 : 0);

                statement.executeUpdate();

                calculateDiscount();

                showAlert(
                        "Siker",
                        "A kedvezmény sikeresen mentve!\n\n"
                                + "Név: " + name + "\n"
                                + "Rendszám: " + plate + "\n"
                                + "Kedvezmény: "
                                + (disabled || employee
                                ? "100%"
                                : discount + " Ft")
                );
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

        String plate = licensePlateField.getText()
                .trim().toUpperCase();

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

            if (deleted > 0) {

                nameField.clear();
                discountField.clear();
                disabledCheckbox.setSelected(false);
                employeeCheckbox.setSelected(false);

                calculateDiscount();
            }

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
