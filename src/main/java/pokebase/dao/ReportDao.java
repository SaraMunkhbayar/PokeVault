package pokebase.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import pokebase.db.Database;
import pokebase.model.QueryResult;

public class ReportDao {

public QueryResult availableTrades() throws SQLException {
    String sql = """
            SELECT U.inventory_id, C.username, P.card_name,
                   S.set_name, U.condition
            FROM UserInventory U
            JOIN Collector C
                ON U.collector_id = C.collector_id
            JOIN Card P
                ON U.card_id = P.card_id
            JOIN CardSet S
                ON P.set_id = S.set_id
            WHERE U.is_for_trade = TRUE
            ORDER BY P.card_name, C.username, U.inventory_id
            """;

    try (Connection connection = Database.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
        return QueryResult.from(rows);
    }
}

public QueryResult collectionSummary() throws SQLException {
    String sql = """
        SELECT C.collector_id, C.username,
               COUNT(U.inventory_id) AS total_cards,
               SUM(U.purchase_price) AS total_purchase_cost
        FROM Collector C
        LEFT JOIN UserInventory U
            ON C.collector_id = U.collector_id
        GROUP BY C.collector_id, C.username
        ORDER BY total_purchase_cost DESC NULLS LAST, C.collector_id
        """;

try (Connection connection = Database.getConnection();
     PreparedStatement statement = connection.prepareStatement(sql);
     ResultSet rows = statement.executeQuery()) {
    return QueryResult.from(rows);
}
}

public QueryResult missingCards(String username) throws SQLException {
    String sql = """
            SELECT P.card_id, P.card_name, S.set_name, P.card_number
            FROM Card P
            JOIN CardSet S
                ON P.set_id = S.set_id
            WHERE NOT EXISTS (
                SELECT *
                FROM UserInventory U
                JOIN Collector C
                    ON U.collector_id = C.collector_id
                WHERE C.username = ?
                  AND U.card_id = P.card_id
            )
            ORDER BY S.set_name, P.card_number
            """;

    try (Connection connection = Database.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setString(1, username);

        try (ResultSet rows = statement.executeQuery()) {
            return QueryResult.from(rows);
        }
    }
}

public QueryResult collectorsInEverySet() throws SQLException {
    String sql = """
            SELECT C.collector_id, C.username
            FROM Collector C
            WHERE EXISTS (
                SELECT *
                FROM CardSet
            )
            AND NOT EXISTS (
                SELECT *
                FROM CardSet S
                WHERE NOT EXISTS (
                    SELECT *
                    FROM UserInventory U
                    JOIN Card P ON U.card_id = P.card_id
                    WHERE U.collector_id = C.collector_id
                      AND P.set_id = S.set_id
                )
            )
            ORDER BY C.username
            """;

    try (Connection connection = Database.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
        return QueryResult.from(rows);
    }
}

public QueryResult topPricedCards() throws SQLException {
    String sql = """
            SELECT C.card_name, S.set_name, P.price_usd
            FROM Card C
            JOIN CardSet S ON C.set_id = S.set_id
            JOIN PriceHistory P ON C.card_id = P.card_id
            WHERE P.price_source = 'Synthetic demo feed'
              AND P.price_usd IS NOT NULL
              AND P.recorded_at = (
                  SELECT MAX(P2.recorded_at)
                  FROM PriceHistory P2
                  WHERE P2.card_id = P.card_id
                    AND P2.price_source = P.price_source
              )
            ORDER BY P.price_usd DESC, C.card_id
            LIMIT 10
            """;

    try (Connection connection = Database.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
        return QueryResult.from(rows);
    }
}

public QueryResult setCompletion(String username) throws SQLException {
    String sql = """
            SELECT S.set_id, S.set_name,
                   COUNT(DISTINCT U.card_id) AS distinct_cards_owned,
                   S.printed_total,
                   ROUND(
                       100.0 * COUNT(DISTINCT U.card_id) / S.printed_total,
                       2
                   ) AS completion_percentage
            FROM CardSet S
            LEFT JOIN Card P ON P.set_id = S.set_id
            LEFT JOIN UserInventory U
                ON U.card_id = P.card_id
               AND U.collector_id = (
                   SELECT C.collector_id
                   FROM Collector C
                   WHERE C.username = ?
               )
            GROUP BY S.set_id, S.set_name, S.printed_total
            ORDER BY S.set_name
            """;

    try (Connection connection = Database.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setString(1, username);

        try (ResultSet rows = statement.executeQuery()) {
            return QueryResult.from(rows);
        }
    }
}
}