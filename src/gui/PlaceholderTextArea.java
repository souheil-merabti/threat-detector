package gui;

import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.JTextArea;

/**
 * A text area that shows a grey hint when it is empty.
 *
 * The hint is only painted. getText() still returns "" when the user
 * has typed nothing, so all the input checks keep working.
 */
public class PlaceholderTextArea extends JTextArea {

    private static final long serialVersionUID = 1L;

    private final String hint;

    public PlaceholderTextArea(String hint, int rows, int columns) {
        super(rows, columns);
        this.hint = hint;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (getText().isEmpty() && !isFocusOwner()) {
            Insets insets = getInsets();
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(UiTheme.FAINT);
            g.drawString(hint, insets.left + 3,
                    insets.top + metrics.getAscent() + 2);
        }
    }
}
