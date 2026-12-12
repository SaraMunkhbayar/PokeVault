package pokebase.dao;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

/** Small helpers shared by the DAOs. */
final class Jdbc {

    private Jdbc() {
    }

    /**
     * Turns search text into an ILIKE pattern that matches anywhere ("chu" becomes "%chu%").
     * % and _ typed by the user are escaped so they match literally.
     * The result is still passed as a ? parameter, never pasted into the SQL.
     */
    static String containsPattern(String text) {
        String trimmed = text == null ? "" : text.trim();
        String escaped = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    static void setNullableInt(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    static void setNullableDate(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setObject(index, value);
        }
    }

    /** UPDATE and DELETE use this: 0 rows changed means someone removed the record in the meantime. */
    static void requireOneRow(int rowsChanged, String what) throws SQLException {
        if (rowsChanged == 0) {
            throw new SQLException("This " + what + " no longer exists. Refresh the list and try again.");
        }
    }
}
