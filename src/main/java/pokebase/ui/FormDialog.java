package pokebase.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * A modal Add/Edit form. Usage:
 *
 *   FormDialog<Collector> dialog = new FormDialog<>(this, "Add collector");
 *   dialog.addField("Username", usernameField, "Up to 50 characters");
 *   Collector saved = dialog.open(() -> build the record (validation), record -> save it with the DAO);
 *
 * Validation errors and database errors (like a duplicate username) appear inside the dialog,
 * which stays open so the user can fix the problem. open() returns null if the user cancels.
 */
public class FormDialog<T> extends JDialog {

    /** Reads the fields and builds the record, throwing Validate.Invalid if something is wrong. */
    @FunctionalInterface
    public interface Builder<T> {
        T build() throws Validate.Invalid;
    }

    /** Saves the record (runs in the background) and returns what was saved. */
    @FunctionalInterface
    public interface Saver<T> {
        T save(T value) throws Exception;
    }

    private static final Color ERROR = new Color(0xC62828);

    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");
    private final List<JComponent> fields = new ArrayList<>();
    private int nextRow = 0;
    private T result;

    public FormDialog(Component parent, String title) {
        super(SwingUtilities.getWindowAncestor(parent), title, ModalityType.APPLICATION_MODAL);
        form.setBorder(BorderFactory.createEmptyBorder(18, 20, 6, 20));
        errorLabel.setForeground(ERROR);
        errorLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        buttons.add(cancelButton);
        buttons.add(saveButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(errorLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        add(form, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(saveButton); // Enter = Save
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW); // Esc = Cancel
    }

    public void addField(String label, JComponent field) {
        addField(label, field, null);
    }

    /** Adds a labeled row. hint (optional) appears in small grey text under the field. */
    public void addField(String label, JComponent field, String hint) {
        GridBagConstraints labelPosition = new GridBagConstraints();
        labelPosition.gridx = 0;
        labelPosition.gridy = nextRow;
        labelPosition.anchor = GridBagConstraints.LINE_START;
        labelPosition.insets = new Insets(6, 0, 0, 14);
        form.add(new JLabel(label), labelPosition);

        GridBagConstraints fieldPosition = new GridBagConstraints();
        fieldPosition.gridx = 1;
        fieldPosition.gridy = nextRow;
        fieldPosition.fill = GridBagConstraints.HORIZONTAL;
        fieldPosition.weightx = 1;
        fieldPosition.insets = new Insets(6, 0, 0, 0);
        form.add(field, fieldPosition);
        fields.add(field);
        nextRow++;

        if (hint != null) {
            JLabel hintLabel = new JLabel(hint);
            hintLabel.setFont(hintLabel.getFont().deriveFont(Font.PLAIN, hintLabel.getFont().getSize2D() - 1f));
            hintLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
            GridBagConstraints hintPosition = new GridBagConstraints();
            hintPosition.gridx = 1;
            hintPosition.gridy = nextRow;
            hintPosition.anchor = GridBagConstraints.LINE_START;
            hintPosition.insets = new Insets(2, 2, 4, 0);
            form.add(hintLabel, hintPosition);
            nextRow++;
        }
    }

    /** Shows the dialog and waits. Returns the saved record, or null if the user cancelled. */
    public T open(Builder<T> builder, Saver<T> saver) {
        saveButton.addActionListener(e -> trySave(builder, saver));
        pack();
        setMinimumSize(new Dimension(Math.max(getWidth(), 460), getHeight()));
        setResizable(false);
        setLocationRelativeTo(getOwner());
        setVisible(true); // Blocks here until the dialog closes.
        return result;
    }

    private void trySave(Builder<T> builder, Saver<T> saver) {
        clearHighlights();
        T value;
        try {
            value = builder.build();
        } catch (Validate.Invalid invalid) {
            showError(invalid.getMessage());
            if (invalid.field() != null) {
                invalid.field().putClientProperty("JComponent.outline", "error"); // FlatLaf red outline
                invalid.field().requestFocusInWindow();
            }
            return;
        }
        setBusy(true);
        Async.run(this, () -> saver.save(value),
                saved -> {
                    result = saved;
                    dispose();
                },
                error -> {
                    setBusy(false);
                    showError(Async.message(error));
                });
    }

    private void showError(String message) {
        String safe = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        errorLabel.setText("<html><body style='width:380px'>" + safe + "</body></html>");
        pack();
    }

    private void clearHighlights() {
        for (JComponent field : fields) {
            field.putClientProperty("JComponent.outline", null);
        }
    }

    private void setBusy(boolean busy) {
        saveButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy);
        saveButton.setText(busy ? "Saving..." : "Save");
    }
}
