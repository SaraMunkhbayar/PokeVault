package pokebase.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import pokebase.db.Database;
import pokebase.model.Card;

/** Insert, search, update and delete for the card catalog. */
public class CardDao {

    // "CAST(? AS VARCHAR) IS NULL OR ..." means "skip this filter when the parameter is null".
    private static final String SEARCH_SQL = """
            SELECT c.card_id, c.set_id, c.card_number, c.card_name, c.supertype, c.rarity, c.hp, s.set_name
            FROM Card c
            JOIN CardSet s ON s.set_id = c.set_id
            WHERE (c.card_name ILIKE ? OR c.card_number ILIKE ? OR c.rarity ILIKE ?)
              AND (CAST(? AS VARCHAR) IS NULL OR c.set_id = ?)
              AND (CAST(? AS VARCHAR) IS NULL OR c.supertype = ?)
            ORDER BY s.release_date DESC NULLS LAST, s.set_name, c.card_number
            """;

    /**
     * Cards whose name, number or rarity contains the text.
     * setId and supertype are optional filters: pass null to include everything.
     */
    public List<Card> search(String text, String setId, String supertype) throws SQLException {
        String pattern = Jdbc.containsPattern(text);
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(SEARCH_SQL)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, setId);
            statement.setString(5, setId);
            statement.setString(6, supertype);
            statement.setString(7, supertype);
            try (ResultSet rows = statement.executeQuery()) {
                List<Card> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new Card(
                            rows.getInt("card_id"),
                            rows.getString("set_id"),
                            rows.getString("card_number"),
                            rows.getString("card_name"),
                            rows.getString("supertype"),
                            rows.getString("rarity"),
                            rows.getObject("hp", Integer.class),
                            rows.getString("set_name")));
                }
                return result;
            }
        }
    }

    /** Every card, for dropdowns. */
    public List<Card> listAll() throws SQLException {
        return search("", null, null);
    }

    public Card insert(Card card) throws SQLException {
        String sql = """
                INSERT INTO Card (set_id, card_number, card_name, supertype, rarity, hp)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING card_id
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, card.setId());
            statement.setString(2, card.cardNumber());
            statement.setString(3, card.cardName());
            statement.setString(4, card.supertype());
            statement.setString(5, card.rarity());
            Jdbc.setNullableInt(statement, 6, card.hp());
            try (ResultSet keys = statement.executeQuery()) {
                keys.next();
                return card.withId(keys.getInt(1));
            }
        }
    }

    public void update(Card card) throws SQLException {
        String sql = """
                UPDATE Card SET set_id = ?, card_number = ?, card_name = ?, supertype = ?, rarity = ?, hp = ?
                WHERE card_id = ?
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, card.setId());
            statement.setString(2, card.cardNumber());
            statement.setString(3, card.cardName());
            statement.setString(4, card.supertype());
            statement.setString(5, card.rarity());
            Jdbc.setNullableInt(statement, 6, card.hp());
            statement.setInt(7, card.id());
            Jdbc.requireOneRow(statement.executeUpdate(), "card");
        }
    }

    /** PostgreSQL refuses (23503) while the card is owned, in a deck or has price history. */
    public void delete(int cardId) throws SQLException {
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM Card WHERE card_id = ?")) {
            statement.setInt(1, cardId);
            Jdbc.requireOneRow(statement.executeUpdate(), "card");
        }
    }
}
