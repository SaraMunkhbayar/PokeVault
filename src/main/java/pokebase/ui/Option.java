package pokebase.ui;

import java.util.function.Predicate;

import javax.swing.JComboBox;

/**
 * A dropdown entry: the value the code uses, plus the text the user sees.
 * Example: new Option<>(collector, collector.username())
 */
public record Option<T>(T value, String label) {

    @Override
    public String toString() {
        return label; // JComboBox displays toString()
    }

    /** Selects the first entry whose value matches. */
    public static <T> void select(JComboBox<Option<T>> box, Predicate<T> matches) {
        for (int i = 0; i < box.getItemCount(); i++) {
            T value = box.getItemAt(i).value();
            if (value != null && matches.test(value)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }
}
