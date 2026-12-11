package pokebase.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JTextField;

/**
 * Input checks that run before anything is sent to the database.
 * Each method returns the cleaned value or throws Invalid with a message for the user.
 * Limits mirror the schema (VARCHAR sizes, CHECK constraints) so most bad input never reaches PostgreSQL.
 */
public final class Validate {

    /** A validation failure, remembering which field to highlight. */
    public static final class Invalid extends Exception {
        private final transient JComponent field;

        public Invalid(String message, JComponent field) {
            super(message);
            this.field = field;
        }

        public JComponent field() {
            return field;
        }
    }

    private static final BigDecimal MAX_MONEY = new BigDecimal("99999999.99"); // NUMERIC(10,2)

    private Validate() {
    }

    public static String required(JTextField field, String label, int maxLength) throws Invalid {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            throw new Invalid(label + " is required.", field);
        }
        return checkLength(text, field, label, maxLength);
    }

    /** Returns null when the field is blank. */
    public static String optional(JTextField field, String label, int maxLength) throws Invalid {
        String text = field.getText().trim();
        return text.isEmpty() ? null : checkLength(text, field, label, maxLength);
    }

    /** Same rule as the CHECK on Collector.email: something@something.something, no spaces. */
    public static String email(JTextField field, int maxLength) throws Invalid {
        String text = required(field, "Email", maxLength);
        if (!text.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new Invalid("Enter a valid email address, like name@example.com.", field);
        }
        return text;
    }

    /** Blank means null. Otherwise a whole number greater than 0. */
    public static Integer optionalPositiveInt(JTextField field, String label) throws Invalid {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new Invalid(label + " must be a whole number, like 60.", field);
        }
        if (value <= 0) {
            throw new Invalid(label + " must be greater than 0.", field);
        }
        return value;
    }

    /** Blank means null. Otherwise an amount of 0 or more with at most 2 decimals; "$" and "," are allowed. */
    public static BigDecimal optionalMoney(JTextField field, String label) throws Invalid {
        String text = field.getText().trim().replace("$", "").replace(",", "");
        if (text.isEmpty()) {
            return null;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new Invalid(label + " must be an amount, like 2.50.", field);
        }
        if (value.signum() < 0) {
            throw new Invalid(label + " can't be negative.", field);
        }
        if (value.scale() > 2) {
            throw new Invalid(label + " can have at most 2 decimal places.", field);
        }
        if (value.compareTo(MAX_MONEY) > 0) {
            throw new Invalid(label + " is too large.", field);
        }
        return value.setScale(2);
    }

    /** Blank means null. Otherwise a date written as YYYY-MM-DD. */
    public static LocalDate optionalDate(JTextField field, String label) throws Invalid {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new Invalid(label + " must be a real date written as YYYY-MM-DD, like 2025-07-01.", field);
        }
    }

    /** The value of the chosen dropdown entry; fails if nothing (or a "none" entry) is chosen. */
    public static <T> T selected(JComboBox<Option<T>> box, String label) throws Invalid {
        Object item = box.getSelectedItem();
        if (item instanceof Option<?> option && option.value() != null) {
            @SuppressWarnings("unchecked")
            T value = (T) option.value();
            return value;
        }
        throw new Invalid("Choose a " + label + ".", box);
    }

    /** For a plain list of strings, like conditions or supertypes. */
    public static String chosen(JComboBox<String> box, String label) throws Invalid {
        Object item = box.getSelectedItem();
        if (item == null || item.toString().isBlank()) {
            throw new Invalid("Choose a " + label + ".", box);
        }
        return item.toString();
    }

    /** For an editable dropdown (suggestions plus free typing). Blank means null. */
    public static String optionalTyped(JComboBox<String> box, String label, int maxLength) throws Invalid {
        Object item = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
        String text = item == null ? "" : item.toString().trim();
        return text.isEmpty() ? null : checkLength(text, box, label, maxLength);
    }

    private static String checkLength(String text, JComponent field, String label, int maxLength) throws Invalid {
        if (text.length() > maxLength) {
            throw new Invalid(label + " can be at most " + maxLength + " characters (yours has "
                    + text.length() + ").", field);
        }
        return text;
    }
}
