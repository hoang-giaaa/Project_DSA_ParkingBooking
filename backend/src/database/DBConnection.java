package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public class DBConnection {

    public static Connection getConnection() throws SQLException {
        Properties properties = loadConfiguration(Path.of("db.properties"));
        return DriverManager.getConnection(properties.getProperty("db.url"), properties);
    }

    static Properties loadConfiguration(Path path) throws SQLException {
        Properties properties = new Properties();

        try (var input = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            input.mark(1);
            if (input.read() != 0xFEFF) input.reset(); // Accept UTF-8 files saved with a BOM.
            properties.load(input);

        } catch (IOException | IllegalArgumentException e) {
            throw new SQLException("Cannot load db.properties. Run from the application directory; "
                    + "copy database/db.properties.example to db.properties and configure MySQL.", e);
        }

        String url = properties.getProperty("db.url");
        String username = properties.getProperty("db.username");
        String password = properties.getProperty("db.password");

        if (url == null || !url.startsWith("jdbc:mysql://") || username == null || username.isBlank()
                || password == null || "YOUR_MYSQL_PASSWORD".equals(password)) {
            throw new SQLException("Configure db.url, db.username and db.password in db.properties. "
                    + "An empty password is supported only when the MySQL account uses one.");
        }

        // Bound connection attempts when MySQL is unavailable during a demo.
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "5000");
        properties.setProperty("socketTimeout", "15000");

        return properties;
    }
}
