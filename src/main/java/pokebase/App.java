package pokebase;

import java.awt.Dimension;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;

import pokebase.ui.MainFrame;

/** Entry point: turns on FlatLaf, then opens the main window. */
public class App {

    public static void main(String[] args) {
        FlatLightLaf.setup();

        // A few FlatLaf style tweaks: rounded corners and row lines in tables.
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
