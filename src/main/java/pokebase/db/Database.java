package pokebase.db;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Hands out JDBC connections using the settings in db.properties.
 * That file sits in the project root and is gitignored, so each teammate keeps their own password.
 * Owner: database/data-layer lead.
 */
public final class Database {

    private static final Path CONFIG_FILE = Path.of("db.properties");
    private static final int LOGIN_TIMEOUT_SECONDS = 5;

    private static Properties settings;

    private Database() {
    }

    /** Opens a new connection. Always use it in try-with-resources so it gets closed. */
    public static Connection getConnection() throws SQLException {
        Properties config = settings();
        DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
        return DriverManager.getConnection(
                config.getProperty("db.url"),
                config.getProperty("db.user"),
                config.getProperty("db.password"));
    }

    private static synchronized Properties settings() throws SQLException {
        if (settings != null) {
            return settings;
        }
        Path file = CONFIG_FILE.toAbsolutePath();
        if (!Files.exists(file)) {
            throw new SQLException("Can't find " + file + ".\n"
                    + "Copy db.properties.example to db.properties and fill in your PostgreSQL password.");
        }
        Properties loaded = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            loaded.load(reader);
        } catch (IOException e) {
            throw new SQLException("Can't read " + file + ": " + e.getMessage(), e);
        }
        for (String key : new String[] {"db.url", "db.user", "db.password"}) {
            if (loaded.getProperty(key, "").isBlank()) {
                throw new SQLException("db.properties is missing a value for " + key + ".");
            }
        }
        settings = loaded;
        return settings;
    }
}
