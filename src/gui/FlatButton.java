package gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;


public class FlatButton extends JButton {

    private static final long serialVersionUID = 1L;

    public enum Style {
        PRIMARY,
        SECONDARY,
        GHOST
    }

    private final Style style;
    private boolean hover;
    private boolean active; // used by the top menu buttons

    public FlatButton(String text, Style style) {
        super(text);
        this.style = style;

        setFont(UiTheme.FONT_BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(9, 18, 9, 18));

        // Hover effect.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });

        updateTextColor();
    }

    /** Marks a menu button as the selected one. */
    public void setActive(boolean active) {
        this.active = active;
        updateTextColor();
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        updateTextColor();
        repaint();
    }

    private void updateTextColor() {
        setForeground(textColor());
    }

    private Color textColor() {
        if (!isEnabled()) {
            return new Color(0x9CA3AF);
        }
        if (active) {
            return Color.WHITE;
        }
        if (style == Style.PRIMARY) {
            return Color.WHITE;
        }
        if (style == Style.SECONDARY) {
            return UiTheme.TEXT;
        }
        return UiTheme.MUTED; 
    }

    private Color fillColor() {
        if (!isEnabled()) {
            return new Color(0xE5E7EB);
        }
        if (active) {
            return UiTheme.ACCENT;
        }

        switch (style) {
            case PRIMARY:
                return hover ? UiTheme.ACCENT_DARK : UiTheme.ACCENT;
            case SECONDARY:
                return hover ? new Color(0xEEF2FF) : Color.WHITE;
            case GHOST:
            default:
                return hover ? new Color(0xE8EAF6) : null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        Color fill = fillColor();
        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width - 1, height - 1, 12, 12);
        }

        // A thin border for the white button.
        if (style == Style.SECONDARY && isEnabled() && !active) {
            g2.setColor(hover ? UiTheme.ACCENT : UiTheme.BORDER);
            g2.drawRoundRect(0, 0, width - 1, height - 1, 12, 12);
        }

        g2.dispose();

        // Let Swing draw the text.
        super.paintComponent(g);
    }
}
