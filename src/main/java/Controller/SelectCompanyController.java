package Controller;

import Model.Company;
import database.Database;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SelectCompanyController {

    @FXML
    private ListView<Company> companyList;

    @FXML
    public void initialize() {
        setupCompanyList();
        loadCompanies();
    }

    private void setupCompanyList() {

        companyList.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(Company company, boolean empty) {
                super.updateItem(company, empty);

                if (empty || company == null) {
                    setText(null);
                } else {
                    setText(
                            company.getName()
                                    + " | Parkolóhelyek: "
                                    + company.getParkingspaceNum()
                                    + " | Mozgáskorlátozott helyek: "
                                    + company.getDisabilityPspaceNum()
                                    + " | Óradíj: "
                                    + company.getPricePHour()
                                    + " Ft"
                    );
                }
            }
        });
    }

    private void loadCompanies() {

        String sql = """
                SELECT id,
                       name,
                       parkingspace_num,
                       disabilityPspace_num,
                       price_p_hour,
                       free
                FROM Companies
                ORDER BY name
                """;

        ObservableList<Company> companies =
                FXCollections.observableArrayList();

        try (
                Connection connection = Database.connect();
                PreparedStatement statement =
                        connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()
        ) {

            while (result.next()) {

                Company company = new Company(
                        result.getInt("id"),
                        result.getString("name"),
                        result.getInt("parkingspace_num"),
                        result.getInt("disabilityPspace_num"),
                        result.getDouble("price_p_hour"),
                        result.getInt("free")
                );

                companies.add(company);
            }

            companyList.setItems(companies);

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Adatbázishiba",
                    "Nem sikerült betölteni a cégeket!\n" + e.getMessage()
            );
        }
    }

    // KIVÁLASZTOTT CÉG MEGNYITÁSA
    @FXML
    private void enterCompany() throws IOException {

        Company selected =
                companyList.getSelectionModel().getSelectedItem();

        if (selected == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Figyelem",
                    "Először válassz ki egy céget!"
            );

            return;
        }

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/dashboard.fxml")
        );

        if (loader.getLocation() == null) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "FXML hiba",
                    "A dashboard.fxml fájl nem található!"
            );

            return;
        }

        Scene scene = new Scene(loader.load());

        DashboardController controller = loader.getController();
        controller.setCompany(selected);

        Stage stage =
                (Stage) companyList.getScene().getWindow();

        stage.setTitle(
                "ParkolóManager - " + selected.getName()
        );

        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    // CÉG TÖRLÉSE
    @FXML
    private void deleteCompany() {

        Company selected =
                companyList.getSelectionModel().getSelectedItem();

        if (selected == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Figyelem",
                    "Először válaszd ki a törölni kívánt céget!"
            );

            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Cég törlése");
        confirmation.setHeaderText("Biztosan törlöd ezt a céget?");
        confirmation.setContentText(
                "Cég neve: " + selected.getName()
                        + "\n\nA művelet nem vonható vissza."
        );

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        String checkSql = """
                SELECT COUNT(*)
                FROM parking
                WHERE company_id = ?
                """;

        String deleteDiscountsSql = """
                DELETE FROM car_discounts
                WHERE company_id = ?
                """;

        String deleteCompanySql = """
                DELETE FROM Companies
                WHERE id = ?
                """;

        try (Connection connection = Database.connect()) {

            connection.setAutoCommit(false);

            try {

                // Ellenőrizzük, hogy van-e parkolási előzmény
                try (PreparedStatement checkStatement =
                             connection.prepareStatement(checkSql)) {

                    checkStatement.setInt(1, selected.getId());

                    try (ResultSet result = checkStatement.executeQuery()) {

                        if (result.next() && result.getInt(1) > 0) {

                            connection.rollback();

                            showAlert(
                                    Alert.AlertType.WARNING,
                                    "A cég nem törölhető",
                                    "Ehhez a céghez már tartozik parkolási előzmény.\n\n"
                                            + "A korábbi parkolások megőrzése érdekében "
                                            + "a törlés nem engedélyezett."
                            );

                            return;
                        }
                    }
                }

                // A céghez tartozó kedvezmények törlése
                try (PreparedStatement discountStatement =
                             connection.prepareStatement(deleteDiscountsSql)) {

                    discountStatement.setInt(1, selected.getId());
                    discountStatement.executeUpdate();
                }

                // Cég törlése
                try (PreparedStatement companyStatement =
                             connection.prepareStatement(deleteCompanySql)) {

                    companyStatement.setInt(1, selected.getId());

                    int deleted = companyStatement.executeUpdate();

                    if (deleted == 0) {
                        throw new SQLException(
                                "A cég törlése nem sikerült."
                        );
                    }
                }

                connection.commit();

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Sikeres törlés",
                        "A(z) " + selected.getName()
                                + " cég sikeresen törölve lett."
                );

                loadCompanies();

            } catch (SQLException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                    Alert.AlertType.ERROR,
                    "Törlési hiba",
                    "Nem sikerült törölni a céget!\n" + e.getMessage()
            );
        }
    }

    // ABLAK BEZÁRÁSA
    @FXML
    private void cancel() {

        Stage stage =
                (Stage) companyList.getScene().getWindow();

        stage.close();
    }

    // ÜZENETEK
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message
    ) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
