package pokebase.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import pokebase.db.Database;
import pokebase.model.CardSet;

/** Insert, search, update and delete for card sets. */
public class CardSetDao {

    private static final String SEARCH_SQL = """
            SELECT s.set_id, s.set_name, s.series, s.release_date, s.printed_total,
                   (SELECT count(*) FROM Card c WHERE c.set_id = s.set_id) AS card_count
            FROM CardSet s
            WHERE s.set_id ILIKE ? OR s.set_name ILIKE ? OR s.series ILIKE ?
            ORDER BY s.release_date DESC NULLS LAST, s.set_name
            """;

    /** Sets whose id, name or series contains the text. Blank text returns every set. */
    public List<CardSet> search(String text) throws SQLException {
        String pattern = Jdbc.containsPattern(text);
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(SEARCH_SQL)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            try (ResultSet rows = statement.executeQuery()) {
                List<CardSet> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new CardSet(
                            rows.getString("set_id"),
                            rows.getString("set_name"),
                            rows.getString("series"),
                            rows.getObject("release_date", LocalDate.class),
                            rows.getObject("printed_total", Integer.class),
                            rows.getInt("card_count")));
                }
                return result;
            }
        }
    }

    public void insert(CardSet set) throws SQLException {
        String sql = """
                INSERT INTO CardSet (set_id, set_name, series, release_date, printed_total)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, set.setId());
            statement.setString(2, set.setName());
            statement.setString(3, set.series());
            Jdbc.setNullableDate(statement, 4, set.releaseDate());
            Jdbc.setNullableInt(statement, 5, set.printedTotal());
            statement.executeUpdate();
        }
    }

    /** Updates everything except set_id, which cards refer to and therefore never changes. */
    public void update(CardSet set) throws SQLException {
        String sql = """
                UPDATE CardSet SET set_name = ?, series = ?, release_date = ?, printed_total = ?
                WHERE set_id = ?
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, set.setName());
            statement.setString(2, set.series());
            Jdbc.setNullableDate(statement, 3, set.releaseDate());
            Jdbc.setNullableInt(statement, 4, set.printedTotal());
            statement.setString(5, set.setId());
            Jdbc.requireOneRow(statement.executeUpdate(), "set");
        }
    }

    /** PostgreSQL refuses (23503) while any card still belongs to the set. */
    public void delete(String setId) throws SQLException {
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM CardSet WHERE set_id = ?")) {
            statement.setString(1, setId);
            Jdbc.requireOneRow(statement.executeUpdate(), "set");
        }
    }
}
