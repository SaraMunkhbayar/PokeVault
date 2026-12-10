package pokebase;

import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatLightLaf;

import pokebase.db.Database;
import pokebase.db.DbErrors;
import pokebase.model.QueryResult;

/**
 * Entry point.
 *
 * For now this only runs a setup check: if the window lists all nine tables with row counts,
 * Java, Maven, FlatLaf, the JDBC driver, db.properties and the database are all working.
 * The GUI lead will replace showSetupCheck() with the real MainFrame.
 */
public class App {

    private static final String ROW_COUNTS_SQL = """
            SELECT 'Collector' AS "Table", count(*) AS "Rows", 3 AS "Sample data has" FROM Collector
            UNION ALL SELECT 'CardSet', count(*), 2 FROM CardSet
            UNION ALL SELECT 'Card', count(*), 6 FROM Card
            UNION ALL SELECT 'UserInventory', count(*), 8 FROM UserInventory
            UNION ALL SELECT 'Deck', count(*), 2 FROM Deck
            UNION ALL SELECT 'DeckCard', count(*), 5 FROM DeckCard
            UNION ALL SELECT 'PriceHistory', count(*), 4 FROM PriceHistory
            UNION ALL SELECT 'TradeTransaction', count(*), 2 FROM TradeTransaction
            UNION ALL SELECT 'TradeItem', count(*), 4 FROM TradeItem
            """;

    public static void main(String[] args) {
        FlatLightLaf.setup();
        SwingUtilities.invokeLater(App::showSetupCheck);
    }

    private static void showSetupCheck() {
        JFrame frame = new JFrame("Pokebase - setup check");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel status = new JLabel("Connecting to PostgreSQL...");
        status.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JTable table = new JTable();
        table.setFillsViewportHeight(true);

        frame.add(status, BorderLayout.NORTH);
        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.setSize(520, 360);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Database work runs off the Swing thread so the window never freezes.
        new SwingWorker<QueryResult, Void>() {
            private String connectedAs;

            @Override
            protected QueryResult doInBackground() throws SQLException {
                try (Connection connection = Database.getConnection();
                        Statement statement = connection.createStatement();
                        ResultSet rows = statement.executeQuery(ROW_COUNTS_SQL)) {
                    DatabaseMetaData meta = connection.getMetaData();
                    connectedAs = meta.getDatabaseProductName() + " " + meta.getDatabaseMajorVersion()
                            + "." + meta.getDatabaseMinorVersion() + " as " + meta.getUserName();
                    return QueryResult.from(rows);
                }
            }

            @Override
            protected void done() {
                try {
                    QueryResult result = get();
                    table.setModel(toTableModel(result));
                    status.setText("Connected to " + connectedAs + ". Setup works!");
                } catch (ExecutionException e) {
                    String message = e.getCause() instanceof SQLException sqlError
                            ? DbErrors.friendlyMessage(sqlError)
                            : String.valueOf(e.getCause());
                    e.getCause().printStackTrace();
                    status.setText("Setup problem: see the error dialog.");
                    JOptionPane.showMessageDialog(frame, message, "Can't load the database",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private static DefaultTableModel toTableModel(QueryResult result) {
        DefaultTableModel model = new DefaultTableModel(result.columns().toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (var row : result.rows()) {
            model.addRow(row.toArray());
        }
        return model;
    }
}
