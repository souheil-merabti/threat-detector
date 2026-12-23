package gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;


public class SideNavButton extends JButton {

    private static final long serialVersionUID = 1L;

    private boolean active;
    private boolean hover;

    public SideNavButton(String text, Icon icon) {
        super(text, icon);

        setFont(UiTheme.FONT_BOLD);
        setForeground(UiTheme.SIDEBAR_TEXT);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setHorizontalAlignment(SwingConstants.LEFT);
        setIconTextGap(14);
        setBorder(new EmptyBorder(12, 22, 12, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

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
    }

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Color.WHITE : UiTheme.SIDEBAR_TEXT);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (active) {
            g2.setColor(UiTheme.SIDEBAR_ACTIVE);
            g2.fillRoundRect(8, 3, w - 16, h - 6, 12, 12);
            g2.setColor(UiTheme.CYAN);
            g2.fillRoundRect(8, 10, 3, h - 20, 3, 3);
        } else if (hover) {
            g2.setColor(UiTheme.SIDEBAR_HOVER);
            g2.fillRoundRect(8, 3, w - 16, h - 6, 12, 12);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
