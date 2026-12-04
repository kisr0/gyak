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
import javafx.scene.control.TextInputDialog;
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

    // Lista megjelenítésének beállítása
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

    // Cégek betöltése az adatbázisból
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

    // Kiválasztott cég megnyitása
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

        String checkSql = """
                SELECT COUNT(*)
                FROM parking
                WHERE company_id = ?
                """;

        String deleteParkingSql = """
                DELETE FROM parking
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

            int parkingCount = 0;

            // Parkolási előzmények ellenőrzése
            try (PreparedStatement statement =
                         connection.prepareStatement(checkSql)) {

                statement.setInt(1, selected.getId());

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        parkingCount = result.getInt(1);
                    }
                }
            }

            // Első megerősítés
            Alert confirmation =
                    new Alert(Alert.AlertType.CONFIRMATION);

            confirmation.setTitle("Cég törlése");
            confirmation.setHeaderText(
                    "Biztosan törlöd ezt a céget?"
            );

            confirmation.setContentText(
                    "Cég neve: " + selected.getName()
                            + "\nParkolási előzmények: " + parkingCount
            );

            if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                    != ButtonType.OK) {
                return;
            }

            // Ha van előzmény, további megerősítés szükséges
            if (parkingCount > 0) {

                Alert warning =
                        new Alert(Alert.AlertType.WARNING);

                warning.setTitle("Végleges törlés");

                warning.setHeaderText(
                        "A cég parkolási előzményei is törlődnek!"
                );

                warning.setContentText(
                        "A művelet során az összes korábbi parkolás "
                                + "és a kapcsolódó kedvezmény törlésre kerül.\n\n"
                                + "Ez a művelet nem vonható vissza."
                );

                if (warning.showAndWait().orElse(ButtonType.CANCEL)
                        != ButtonType.OK) {
                    return;
                }

                // Törlési kód bekérése
                TextInputDialog codeDialog = new TextInputDialog();

                codeDialog.setTitle("Törlési kód");

                codeDialog.setHeaderText(
                        "Végleges cégtörlés megerősítése"
                );

                codeDialog.setContentText(
                        "A törléshez írd be pontosan ezt:\n\n"
                                + "Igen Törlés"
                );

                String enteredCode = codeDialog.showAndWait().orElse("");

                if (!"Igen Törlés".equals(enteredCode)) {

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Törlés megszakítva",
                            "A megadott szöveg nem megfelelő. "
                                    + "A cég nem lett törölve."
                    );

                    return;
                }
            }

            // Törlés tranzakcióban
            connection.setAutoCommit(false);

            try {

                // Parkolási előzmények törlése
                try (PreparedStatement statement =
                             connection.prepareStatement(deleteParkingSql)) {

                    statement.setInt(1, selected.getId());
                    statement.executeUpdate();
                }

                // Kedvezmények törlése
                try (PreparedStatement statement =
                             connection.prepareStatement(deleteDiscountsSql)) {

                    statement.setInt(1, selected.getId());
                    statement.executeUpdate();
                }

                // Cég törlése
                try (PreparedStatement statement =
                             connection.prepareStatement(deleteCompanySql)) {

                    statement.setInt(1, selected.getId());

                    int deleted = statement.executeUpdate();

                    if (deleted == 0) {
                        throw new SQLException(
                                "A cég nem található az adatbázisban."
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

    // Ablak bezárása
    @FXML
    private void cancel() {

        Stage stage =
                (Stage) companyList.getScene().getWindow();

        stage.close();
    }

    // Üzenetek megjelenítése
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
