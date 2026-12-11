package pokebase.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * The shared layout and behavior of every Add/Search/Edit/Delete screen:
 *
 *   Title and description
 *   Search box + extra filters + Search button
 *   Results table (click a header to sort, double-click a row to edit)
 *   Add / Edit / Delete buttons + result count
 *
 * A screen only fills in the parts that differ: how to search, the editor form, and how to delete.
 */
public abstract class CrudPanel<T> extends JPanel {

    protected final StatusBar status;
    protected final JTextField searchField = new JTextField(22);
    protected final ListTableModel<T> model;
    protected final JTable table;

    private final String singular;
    private final String plural;
    private final JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");
    private final JLabel countLabel = new JLabel(" ");

    protected CrudPanel(String title, String description, String singular, String plural,
            String searchHint, StatusBar status, List<ListTableModel.Column<T>> columns) {
        super(new BorderLayout(0, 12));
        this.status = status;
        this.singular = singular;
        this.plural = plural;
        setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        // Header: title, description, search row
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, titleLabel.getFont().getSize2D() + 8f));
        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setForeground(UIManager.getColor("Label.disabledForeground"));

        searchField.putClientProperty("JTextField.placeholderText", searchHint); // FlatLaf grey hint text
        searchField.putClientProperty("JTextField.showClearButton", true);
        searchField.addActionListener(e -> refresh()); // Enter runs the search
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> refresh());
        filterBar.add(new JLabel("Search"));
        filterBar.add(searchField);
        filterBar.add(searchButton);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        for (JComponent part : new JComponent[] {titleLabel, descriptionLabel, filterBar}) {
            part.setAlignmentX(LEFT_ALIGNMENT);
        }
        filterBar.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0)); // line up with the title
        header.add(titleLabel);
        header.add(Box.createVerticalStrut(2));
        header.add(descriptionLabel);
        header.add(Box.createVerticalStrut(14));
        header.add(filterBar);

        // Results table
        model = new ListTableModel<>(columns);
        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(BigDecimal.class, new MoneyRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    onEdit();
                }
            }
        });

        // Buttons
        JButton addButton = new JButton("Add " + singular);
        addButton.addActionListener(e -> onAdd());
        editButton.addActionListener(e -> onEdit());
        deleteButton.addActionListener(e -> onDelete());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        countLabel.setForeground(UIManager.getColor("Label.disabledForeground"));

        JPanel footer = new JPanel(new BorderLayout());
        footer.add(buttons, BorderLayout.WEST);
        footer.add(countLabel, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        updateButtons();
    }

    // ---- What each screen fills in -------------------------------------------------------

    /**
     * Read the search box and filters NOW (on the Swing thread) and return the database call to run.
     * Example: String text = searchField.getText(); return () -> dao.search(text);
     */
    protected abstract Async.DbCall<List<T>> prepareSearch();

    /** Show the Add (existing == null) or Edit form. Return the saved record, or null if cancelled. */
    protected abstract T showEditor(T existing);

    /** Delete the record. Runs in the background. */
    protected abstract void deleteRecord(T row) throws Exception;

    /** Short description for messages, e.g. "collector ash_demo". */
    protected abstract String describe(T row);

    /** Optional extra warning in the delete confirmation, e.g. what will be deleted along with it. */
    protected String deleteWarning(T row) {
        return null;
    }

    /** Adds a filter (dropdown, checkbox...) to the search row, before the Search button. */
    protected void addFilter(String label, JComponent filter) {
        int beforeSearchButton = filterBar.getComponentCount() - 1;
        if (label != null) {
            filterBar.add(new JLabel(label), beforeSearchButton++);
        }
        filterBar.add(filter, beforeSearchButton);
    }

    /** Called whenever the user opens this screen. Screens with dropdowns override it to reload them. */
    public void onShown() {
        refresh();
    }

    // ---- Shared behavior -------------------------------------------------------------------

    public void refresh() {
        Async.run(this, prepareSearch(), rows -> {
            model.setRows(rows);
            countLabel.setText(rows.size() + " " + (rows.size() == 1 ? singular : plural));
            updateButtons();
        });
    }

    private void onAdd() {
        T saved = showEditor(null);
        if (saved != null) {
            status.success("Added " + describe(saved) + ".");
            refresh();
        }
    }

    private void onEdit() {
        T row = selectedRow();
        if (row == null) {
            return;
        }
        T saved = showEditor(row);
        if (saved != null) {
            status.success("Saved changes to " + describe(saved) + ".");
            refresh();
        }
    }

    private void onDelete() {
        T row = selectedRow();
        if (row == null) {
            return;
        }
        String warning = deleteWarning(row);
        String question = "Delete " + describe(row) + "?"
                + (warning != null ? "\n\n" + warning : "")
                + "\n\nThis can't be undone.";
        int answer = JOptionPane.showConfirmDialog(this, question, "Delete " + singular,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            deleteRecord(row);
            return null;
        }, ignored -> {
            status.success("Deleted " + describe(row) + ".");
            refresh();
        }, error -> {
            status.error("Couldn't delete " + describe(row) + ".");
            Async.showError(this, "Can't delete this " + singular, error);
        });
    }

    protected T selectedRow() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : model.getRow(table.convertRowIndexToModel(viewRow));
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
    }

    /** Shows BigDecimal columns as $2.50, right-aligned. */
    private static class MoneyRenderer extends DefaultTableCellRenderer {
        private final NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);

        MoneyRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value == null ? "" : format.format(value));
        }
    }
}
