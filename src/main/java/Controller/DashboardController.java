package Controller;

import database.Database;
import Model.Company;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.util.Locale;

public class DashboardController {

    @FXML
    private Label companyNameLabel;

    @FXML
    private Label totalSpacesLabel;

    @FXML
    private Label disabilitySpacesLabel;

    @FXML
    private Label occupiedSpacesLabel;

    @FXML
    private Label freeSpacesLabel;

    @FXML
    private Label priceLabel;

    @FXML
    private Label dailyRevenueLabel;

    @FXML
    private Label dailyCheckoutLabel;

    @FXML
    private Label occupancyPercentLabel;

    @FXML
    private ProgressBar occupancyProgressBar;

    private Company company;

    public void setCompany(Company company) {
        this.company = company;
        loadDashboard();
    }

    @FXML
    private void openEntry() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/entry.fxml")
        );

        Scene scene = new Scene(loader.load());

        EntryController controller = loader.getController();
        controller.setCompany(company);

        Stage stage = new Stage();
        stage.setTitle("Jármű behajtása");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(companyNameLabel.getScene().getWindow());
        stage.setScene(scene);
        stage.setResizable(false);
        stage.showAndWait();

        loadDashboard();
    }

    @FXML
    private void openSearch() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/search.fxml")
        );

        Scene scene = new Scene(loader.load());

        SearchController controller = loader.getController();
        controller.setCompany(company);

        Stage stage = new Stage();
        stage.setTitle("Rendszám kereső");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(companyNameLabel.getScene().getWindow());
        stage.setScene(scene);
        stage.showAndWait();

        loadDashboard();
    }

    @FXML
    private void openSettings() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/settings.fxml")
        );

        Scene scene = new Scene(loader.load());

        SettingsController controller = loader.getController();
        controller.setCompany(company);

        Stage stage = new Stage();
        stage.setTitle("Beállítások");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(companyNameLabel.getScene().getWindow());
        stage.setScene(scene);
        stage.setResizable(false);
        stage.showAndWait();

        loadDashboard();
    }

    @FXML
    private void openDiscounts() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/discount.fxml")
        );

        Scene scene = new Scene(loader.load());

        DiscountController controller = loader.getController();
        controller.setCompany(company);

        Stage stage = new Stage();
        stage.setTitle("Kedvezmények");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(companyNameLabel.getScene().getWindow());
        stage.setScene(scene);
        stage.setResizable(false);
        stage.showAndWait();

        loadDashboard();
    }

    @FXML
    private void openBeneficiaries() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/beneficiaries.fxml")
        );

        Scene scene = new Scene(loader.load());

        BeneficiaryListController controller = loader.getController();
        controller.setCompany(company);

        Stage stage = new Stage();
        stage.setTitle("Kedvezményezett lista");
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(companyNameLabel.getScene().getWindow());
        stage.setScene(scene);
        stage.showAndWait();

        loadDashboard();
    }

    private void loadDashboard() {

        if (company == null) {
            return;
        }

        companyNameLabel.setText(company.getName());

        totalSpacesLabel.setText(
                String.valueOf(company.getParkingspaceNum())
        );

        disabilitySpacesLabel.setText(
                String.valueOf(company.getDisabilityPspaceNum())
        );

        priceLabel.setText(
                company.getPricePHour() + " Ft / óra"
        );

        String sql = """
                SELECT
                    COUNT(CASE WHEN check_out IS NULL THEN 1 END) AS occupied,
                    COALESCE(SUM(
                        CASE
                            WHEN check_out IS NOT NULL
                            AND date(check_out) = date('now', 'localtime')
                            THEN COALESCE(paymant, 0)
                            ELSE 0
                        END
                    ), 0) AS daily_revenue,
                    COUNT(
                        CASE
                            WHEN check_out IS NOT NULL
                            AND date(check_out) = date('now', 'localtime')
                            THEN 1
                        END
                    ) AS daily_checkouts
                FROM parking
                WHERE company_id = ?
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, company.getId());

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    int occupied = result.getInt("occupied");
                    int total = company.getParkingspaceNum();
                    int free = Math.max(0, total - occupied);

                    double revenue = result.getDouble("daily_revenue");
                    int checkouts = result.getInt("daily_checkouts");

                    occupiedSpacesLabel.setText(
                            String.valueOf(occupied)
                    );

                    freeSpacesLabel.setText(
                            String.valueOf(free)
                    );

                    NumberFormat moneyFormat =
                            NumberFormat.getIntegerInstance(
                                    new Locale("hu", "HU")
                            );

                    dailyRevenueLabel.setText(
                            moneyFormat.format(revenue) + " Ft"
                    );

                    dailyCheckoutLabel.setText(
                            String.valueOf(checkouts) + " db"
                    );

                    double occupancy = total > 0
                            ? (double) occupied / total
                            : 0;

                    occupancyProgressBar.setProgress(
                            Math.min(1.0, occupancy)
                    );

                    occupancyPercentLabel.setText(
                            new DecimalFormat("0.0").format(
                                    occupancy * 100
                            ) + "%"
                    );
                }
            }

        } catch (SQLException e) {

            e.printStackTrace();

            occupiedSpacesLabel.setText("Hiba");
            freeSpacesLabel.setText("Hiba");
            dailyRevenueLabel.setText("Hiba");
            dailyCheckoutLabel.setText("Hiba");
            occupancyPercentLabel.setText("Hiba");
            occupancyProgressBar.setProgress(0);
        }
    }
}
