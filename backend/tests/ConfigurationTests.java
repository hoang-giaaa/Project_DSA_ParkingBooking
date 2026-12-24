package database;

import java.nio.file.Files;
import java.sql.SQLException;

/** Configuration failures must be detected before any network connection. */
public final class ConfigurationTests {
    public static void main(String[] args) throws Exception {
        var directory = Files.createDirectories(java.nio.file.Path.of("bin",
                "parking-config-test-" + java.util.UUID.randomUUID()));
        var config = directory.resolve("db.properties");
        try {
            invalid(() -> DBConnection.loadConfiguration(config));
            Files.writeString(config, "db.url=jdbc:mysql://localhost/demo\ndb.username=demo\n");
            invalid(() -> DBConnection.loadConfiguration(config));
            Files.writeString(config, "db.url=jdbc:mysql://localhost/demo\ndb.username=demo\ndb.password=YOUR_MYSQL_PASSWORD\n");
            invalid(() -> DBConnection.loadConfiguration(config));
            Files.writeString(config, "db.url=jdbc:mysql://localhost/demo\ndb.username=demo\ndb.password=mật-khẩu\n");
            var properties = DBConnection.loadConfiguration(config);
            if (!"mật-khẩu".equals(properties.getProperty("password"))
                    || !"5000".equals(properties.getProperty("connectTimeout"))) {
                throw new AssertionError("UTF-8 configuration or connection timeout missing");
            }
            Files.writeString(config, "db.url=jdbc:mysql://localhost/demo\ndb.username=demo\ndb.password=\n");
            DBConnection.loadConfiguration(config); // MySQL may explicitly use an empty password.
            Files.writeString(config, "\uFEFFdb.url=jdbc:mysql://localhost/demo\ndb.username=demo\ndb.password=demo\n");
            DBConnection.loadConfiguration(config); // Windows editors may write a UTF-8 BOM.
        } finally {
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
        System.out.println("Database configuration validation tests passed (no MySQL required).");
    }

    private static void invalid(Action action) throws Exception {
        try { action.run(); } catch (SQLException expected) { return; }
        throw new AssertionError("Invalid configuration accepted");
    }
    @FunctionalInterface private interface Action { void run() throws Exception; }
}
