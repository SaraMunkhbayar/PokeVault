package pokebase.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import pokebase.db.Database;
import pokebase.model.InventoryItem;

/** Insert, search, update and delete for the copies collectors own (UserInventory). */
public class InventoryDao {

    // Joins four tables so each copy shows its owner, card and set by name.
    private static final String SEARCH_SQL = """
            SELECT i.inventory_id, i.collector_id, i.card_id, i.condition, i.purchase_price,
                   i.acquisition_date, i.is_for_trade,
                   o.username, c.card_name, s.set_name, c.card_number
            FROM UserInventory i
            JOIN Collector o ON o.collector_id = i.collector_id
            JOIN Card c ON c.card_id = i.card_id
            JOIN CardSet s ON s.set_id = c.set_id
            WHERE (CAST(? AS INTEGER) IS NULL OR i.collector_id = ?)
              AND (c.card_name ILIKE ? OR s.set_name ILIKE ?)
              AND (NOT ? OR i.is_for_trade)
            ORDER BY lower(o.username), c.card_name, i.acquisition_date
            """;

    /**
     * Copies whose card or set name contains the text.
     * collectorId is optional (null = every collector); forTradeOnly limits results to copies offered for trade.
     */
    public List<InventoryItem> search(Integer collectorId, String text, boolean forTradeOnly) throws SQLException {
        String pattern = Jdbc.containsPattern(text);
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(SEARCH_SQL)) {
            Jdbc.setNullableInt(statement, 1, collectorId);
            Jdbc.setNullableInt(statement, 2, collectorId);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            statement.setBoolean(5, forTradeOnly);
            try (ResultSet rows = statement.executeQuery()) {
                List<InventoryItem> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new InventoryItem(
                            rows.getInt("inventory_id"),
                            rows.getInt("collector_id"),
                            rows.getInt("card_id"),
                            rows.getString("condition"),
                            rows.getBigDecimal("purchase_price"),
                            rows.getObject("acquisition_date", LocalDate.class),
                            rows.getBoolean("is_for_trade"),
                            rows.getString("username"),
                            rows.getString("card_name"),
                            rows.getString("set_name"),
                            rows.getString("card_number")));
                }
                return result;
            }
        }
    }

    public InventoryItem insert(InventoryItem item) throws SQLException {
        String sql = """
                INSERT INTO UserInventory
                    (collector_id, card_id, condition, purchase_price, acquisition_date, is_for_trade)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING inventory_id
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, item.collectorId());
            statement.setInt(2, item.cardId());
            statement.setString(3, item.condition());
            statement.setBigDecimal(4, item.purchasePrice());
            Jdbc.setNullableDate(statement, 5, item.acquisitionDate());
            statement.setBoolean(6, item.forTrade());
            try (ResultSet keys = statement.executeQuery()) {
                keys.next();
                return item.withId(keys.getInt(1));
            }
        }
    }

    /**
     * Updates condition, price, date and the for-trade flag.
     * Owner and card never change here: ownership only moves through trades.
     */
    public void update(InventoryItem item) throws SQLException {
        String sql = """
                UPDATE UserInventory
                SET condition = ?, purchase_price = ?, acquisition_date = ?, is_for_trade = ?
                WHERE inventory_id = ?
                """;
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, item.condition());
            statement.setBigDecimal(2, item.purchasePrice());
            Jdbc.setNullableDate(statement, 3, item.acquisitionDate());
            statement.setBoolean(4, item.forTrade());
            statement.setInt(5, item.id());
            Jdbc.requireOneRow(statement.executeUpdate(), "copy");
        }
    }

    /** PostgreSQL refuses (23503) if the copy is part of a trade. */
    public void delete(int inventoryId) throws SQLException {
        String sql = "DELETE FROM UserInventory WHERE inventory_id = ?";
        try (Connection connection = Database.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, inventoryId);
            Jdbc.requireOneRow(statement.executeUpdate(), "copy");
        }
    }
}
