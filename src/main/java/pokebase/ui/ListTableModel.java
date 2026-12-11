package pokebase.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

/**
 * A JTable model backed by a list of records.
 * Each column says its header, its type (for sorting and display) and how to read it from a row.
 */
public class ListTableModel<T> extends AbstractTableModel {

    public record Column<R>(String name, Class<?> type, Function<R, Object> value) {
    }

    /** Shorthand used by the screens: column("Username", String.class, Collector::username) */
    public static <R> Column<R> column(String name, Class<?> type, Function<R, Object> value) {
        return new Column<>(name, type, value);
    }

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    public ListTableModel(List<Column<T>> columns) {
        this.columns = columns;
    }

    public void setRows(List<T> newRows) {
        rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public T getRow(int modelRow) {
        return rows.get(modelRow);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name();
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return columns.get(column).type();
    }

    @Override
    public Object getValueAt(int row, int column) {
        return columns.get(column).value().apply(rows.get(row));
    }
}
