package pokebase.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import pokebase.db.Database;
import pokebase.model.Collector;

/** Insert, search, update and delete for collectors. Every statement uses ? parameters. */
public class CollectorDao {

    private static final String SEARCH_SQL = """
            SELECT c.collector_id, c.username, c.email,
                   (SELECT count(*) FROM UserInventory i WHERE i.collector_id = c.collector_id) AS cards_owned,
                   (SELECT count(*) FROM Deck d WHERE d.collector_id = c.collector_id) AS deck_count
            FROM Collector c
            WHERE c.username ILIKE ? OR c.email ILIKE ?
            ORDER BY lower(c.username)
            """;

    /** Collectors whose username or email contains the text, ignoring case. Blank text returns everyone. */
    public List<Collector> search(String text) throws SQLException {
        String pattern = Jdbc.containsPattern(text);
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(SEARCH_SQL)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            try (ResultSet rows = statement.executeQuery()) {
                List<Collector> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new Collector(
                            rows.getInt("collector_id"),
                            rows.getString("username"),
                            rows.getString("email"),
                            rows.getInt("cards_owned"),
                            rows.getInt("deck_count")));
                }
                return result;
            }
        }
    }

    /** Inserts the collector and returns it with the id the database assigned. */
    public Collector insert(Collector collector) throws SQLException {
        String sql = "INSERT INTO Collector (username, email) VALUES (?, ?) RETURNING collector_id";
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, collector.username());
            statement.setString(2, collector.email());
            try (ResultSet keys = statement.executeQuery()) {
                keys.next();
                return new Collector(keys.getInt(1), collector.username(), collector.email());
            }
        }
    }

    public void update(Collector collector) throws SQLException {
        String sql = "UPDATE Collector SET username = ?, email = ? WHERE collector_id = ?";
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, collector.username());
            statement.setString(2, collector.email());
            statement.setInt(3, collector.id());
            Jdbc.requireOneRow(statement.executeUpdate(), "collector");
        }
    }

    /**
     * Deletes the collector. Their decks are deleted too (ON DELETE CASCADE).
     * PostgreSQL refuses (SQLState 23503) if they still own cards or are part of a trade.
     */
    public void delete(int collectorId) throws SQLException {
        String sql = "DELETE FROM Collector WHERE collector_id = ?";
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, collectorId);
            Jdbc.requireOneRow(statement.executeUpdate(), "collector");
        }
    }
}
