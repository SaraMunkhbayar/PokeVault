package pokebase.ui;

import java.awt.Color;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;

/** The strip along the bottom of the window that confirms what just happened. */
public class StatusBar extends JLabel {

    private static final Color SUCCESS = new Color(0x2E7D32);
    private static final Color ERROR = new Color(0xC62828);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    public StatusBar() {
        super("Ready");
        Color line = UIManager.getColor("Separator.foreground");
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, line != null ? line : Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
    }

    public void success(String message) {
        show(message, SUCCESS);
    }

    public void error(String message) {
        show(message, ERROR);
    }

    private void show(String message, Color color) {
        setForeground(color);
        setText(LocalTime.now().format(TIME) + "   " + message);
    }
}
