package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;

public class Database {

    private static final String URL =
            "jdbc:sqlite:database/projektParkolas.db";

    public static Connection connect() throws SQLException {

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "Az SQLite JDBC driver nem található! " +
                            "Ellenőrizd a Maven dependency-t.", e
            );
        }

        Connection connection = DriverManager.getConnection(URL);

        try {
            ensureVehicleTypeColumn(connection);
            return connection;
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                e.addSuppressed(closeException);
            }
            throw e;
        }
    }

    private static void ensureVehicleTypeColumn(Connection connection)
            throws SQLException {

        try (Statement statement = connection.createStatement()) {

            boolean carsExists = false;

            try (ResultSet result =
                         statement.executeQuery("PRAGMA table_info(cars)")) {

                while (result.next()) {
                    carsExists = true;

                    if ("vehicle_type".equalsIgnoreCase(
                            result.getString("name"))) {
                        return;
                    }
                }
            }

            if (!carsExists) {
                throw new SQLException(
                        "A cars tábla nem található az adatbázisban!");
            }

            statement.executeUpdate("""
                    ALTER TABLE cars ADD COLUMN vehicle_type TEXT NOT NULL
                    DEFAULT 'CAR'
                    CHECK (vehicle_type IN ('CAR', 'MOTORCYCLE', 'TRUCK'))
                    """);
        }
    }
}