package pokebase.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

import pokebase.dao.CollectorDao;
import pokebase.dao.ReportDao;
import pokebase.model.QueryResult;

final class ReportsPanel extends JPanel {
    private enum Report {
        AVAILABLE_TRADES("Cards available for trade", false),
        COLLECTION_SUMMARY("Collection summary", false),
        MISSING_CARDS("Missing cards", true),
        EVERY_SET("Collectors with cards from every set", false),
        TOP_PRICES("Highest-priced cards", false),
        SET_COMPLETION("Set completion", true);

        private final String label;
        private final boolean needsCollector;

        Report(String label, boolean needsCollector) {
            this.label = label;
            this.needsCollector = needsCollector;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final CollectorDao collectors = new CollectorDao();
    private final ReportDao reports = new ReportDao();
    private final JComboBox<Report> report = new JComboBox<>(Report.values());
    private final JComboBox<String> collector = new JComboBox<>();
    private final JLabel collectorLabel = new JLabel("Collector");
    private final JButton run = new JButton("Run report");
    private final JTable table = new JTable();
    private final StatusBar status;
    private boolean busy;

    ReportsPanel(StatusBar status) {
        super(new BorderLayout(0, 12));
        this.status = status;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JLabel reportLabel = new JLabel("Report");
        reportLabel.setLabelFor(report);
        collectorLabel.setLabelFor(collector);
        controls.add(reportLabel);
        controls.add(report);
        controls.add(collectorLabel);
        controls.add(collector);
        controls.add(run);
        add(controls, BorderLayout.NORTH);
        table.setFillsViewportHeight(true);
        add(new JScrollPane(table), BorderLayout.CENTER);
        report.addActionListener(event -> {
            table.setModel(new javax.swing.table.DefaultTableModel());
            updateControls();
        });
        collector.addActionListener(event -> {
            table.setModel(new javax.swing.table.DefaultTableModel());
            updateControls();
        });
        run.addActionListener(event -> runReport());
        updateControls();
    }

    void onShown() {
        if (busy) {
            return;
        }
        busy = true;
        updateControls();
        String previous = (String) collector.getSelectedItem();
        Async.run(this, () -> collectors.search(""), rows -> {
            collector.removeAllItems();
            rows.forEach(row -> collector.addItem(row.username()));
            if (previous != null) {
                collector.setSelectedItem(previous);
            }
            busy = false;
            updateControls();
        }, error -> fail("Could not load collectors", error));
    }

    private void updateControls() {
        Report selected = (Report) report.getSelectedItem();
        collectorLabel.setVisible(selected.needsCollector);
        collector.setVisible(selected.needsCollector);
        report.setEnabled(!busy);
        collector.setEnabled(!busy);
        run.setEnabled(!busy && (!selected.needsCollector || collector.getSelectedItem() != null));
    }

    private void runReport() {
        Report selected = (Report) report.getSelectedItem();
        String username = (String) collector.getSelectedItem();
        busy = true;
        updateControls();
        Async.run(this, () -> query(selected, username), result -> {
            table.setModel(new AbstractTableModel() {
                @Override public int getRowCount() { return result.rows().size(); }
                @Override public int getColumnCount() { return result.columns().size(); }
                @Override public String getColumnName(int column) {
                    return result.columns().get(column).replace('_', ' ');
                }
                @Override public Object getValueAt(int row, int column) {
                    return result.rows().get(row).get(column);
                }
            });
            status.success(selected + ": " + result.rows().size() + " rows");
            busy = false;
            updateControls();
        }, error -> fail("Could not run report", error));
    }

    private QueryResult query(Report selected, String username) throws SQLException {
        return switch (selected) {
            case AVAILABLE_TRADES -> reports.availableTrades();
            case COLLECTION_SUMMARY -> reports.collectionSummary();
            case MISSING_CARDS -> reports.missingCards(username);
            case EVERY_SET -> reports.collectorsInEverySet();
            case TOP_PRICES -> reports.topPricedCards();
            case SET_COMPLETION -> reports.setCompletion(username);
        };
    }

    private void fail(String message, Throwable error) {
        busy = false;
        updateControls();
        status.error(message);
        Async.showError(this, message, error);
    }
}
