package database;

/** Read-only connectivity and schema checks; never initializes or resets data. */
public final class DatabaseCheck {
    private DatabaseCheck() {}

    public static void main(String[] args) {
        try (var connection = DBConnection.getConnection(); var statement = connection.createStatement()) {
            statement.setQueryTimeout(10);
            // LIMIT 0 checks table/column availability without retrieving personal records.
            String[] queries = {
                "SELECT UserID, account_role FROM USER LIMIT 0",
                "SELECT VehicleID, VehicleSize FROM VEHICLE LIMIT 0",
                "SELECT lot_id, LotName FROM PARKINGLOT LIMIT 0",
                "SELECT lot_id, bay_number, bay_status, distance_to_exit_m FROM PARKINGBAY LIMIT 0",
                "SELECT BookingID, StartTime, EndTime, bay_number FROM BOOKING LIMIT 0",
                "SELECT vehicle_size, bay_size, fit_rank FROM VEHICLE_BAY_SIZE LIMIT 0",
                "SELECT log_id, BookingID, bay_number, parking_fee FROM PARKINGLOGS LIMIT 0",
                "SELECT Tariff_ID, hourly_rate FROM TARIFF LIMIT 0",
                "SELECT lot_id, Tariff_ID, effective_date FROM APPLIESTARIF LIMIT 0",
                "SELECT BookingID, reason FROM CANCELLATION LIMIT 0"
            };
            for (String query : queries) {
                try (var ignored = statement.executeQuery(query)) { /* Validate schema only. */ }
            }
            System.out.println("MySQL connection and required application columns passed.");
            System.out.println("This does not verify seed data, tariffs, constraints or business flows.");
        } catch (java.sql.SQLException exception) {
            // Avoid printing connection URLs, credentials or customer records.
            System.err.println("Database check failed. Verify db.properties, MySQL, JDBC driver and scripts 01-08.");
            System.err.println("SQLState=" + exception.getSQLState() + "; code=" + exception.getErrorCode());
            System.exit(1);
        }
    }
}
