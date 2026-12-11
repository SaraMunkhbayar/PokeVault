package pokebase.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/** The main window: navigation on the left, the current screen on the right, status bar at the bottom. */
public class MainFrame extends JFrame {

    private final JTabbedPane screens = new JTabbedPane(JTabbedPane.LEFT);

    public MainFrame() {
        super("PokeVault");
        StatusBar status = new StatusBar();

        screens.putClientProperty("JTabbedPane.minimumTabWidth", 150); // FlatLaf: even-width nav items
        screens.addTab("Collectors", new CollectorsPanel(status));
        screens.addTab("Card Sets", comingSoon("Card Sets", "Expansions that cards are printed in."));
        screens.addTab("Cards", comingSoon("Cards", "The card catalog."));
        screens.addTab("Collection", comingSoon("Collection", "The copies each collector owns."));
        screens.addTab("Decks", comingSoon("Decks", "Build decks from the card catalog."));
        screens.addTab("Prices", comingSoon("Prices", "Record and browse card price history."));
        screens.addTab("Reports", comingSoon("Reports", "Run the team's SQL queries and see the results."));
        screens.addTab("Trades", comingSoon("Trades", "Trade cards with other collectors."));

        // Reload a screen's data every time the user switches to it.
        screens.addChangeListener(e -> showCurrentScreen());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                showCurrentScreen(); // The first load also checks the database connection.
            }
        });

        add(screens, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
    }

    private void showCurrentScreen() {
        Component current = screens.getSelectedComponent();
        if (current instanceof CrudPanel<?> screen) {
            screen.onShown();
        }
    }

    private static JPanel comingSoon(String title, String description) {
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, heading.getFont().getSize2D() + 8f));
        JLabel text = new JLabel(description + " Coming soon.", SwingConstants.CENTER);
        text.setForeground(UIManager.getColor("Label.disabledForeground"));

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(200, 20, 20, 20));
        panel.add(heading, BorderLayout.NORTH);
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }
}
