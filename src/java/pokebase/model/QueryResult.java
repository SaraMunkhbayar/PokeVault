package pokebase.model;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Column names plus rows, for any query.
 * The Reports screen uses this so one JTable can display every report.
 */
public record QueryResult(List<String> columns, List<List<Object>> rows) {

    /** Reads every row of the result set. Call it inside try-with-resources. */
    public static QueryResult from(ResultSet resultSet) throws SQLException {
        ResultSetMetaData meta = resultSet.getMetaData();
        int columnCount = meta.getColumnCount();

        List<String> columns = new ArrayList<>();
        for (int i = 1; i <= columnCount; i++) {
            columns.add(meta.getColumnLabel(i));
        }

        List<List<Object>> rows = new ArrayList<>();
        while (resultSet.next()) {
            List<Object> row = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                row.add(resultSet.getObject(i));
            }
            rows.add(row);
        }
        return new QueryResult(List.copyOf(columns), rows);
    }
}