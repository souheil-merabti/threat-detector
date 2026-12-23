package gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;


public class RoundedPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final int radius;
    private Color fill;
    private Color line;
    private boolean shadow;

    public RoundedPanel(LayoutManager layout, int radius) {
        super(layout);
        this.radius = radius;
        setOpaque(false);
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    public void setLine(Color line) {
        this.line = line;
        repaint();
    }


    public void setShadow(boolean shadow) {
        this.shadow = shadow;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        if (shadow) {
        
            for (int i = 3; i >= 1; i--) {
                g2.setColor(new Color(15, 23, 42, 8 * i));
                g2.fillRoundRect(4 + i, 6 + i, width - 8 - 2 * i,
                        height - 10 - 2 * i, radius, radius);
            }
        }

        int x = shadow ? 2 : 0;
        int y = shadow ? 2 : 0;
        int w = width - (shadow ? 4 : 1);
        int h = height - (shadow ? 6 : 1);

        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(x, y, w, h, radius, radius);
        }

        if (line != null) {
            g2.setColor(line);
            g2.drawRoundRect(x, y, w, h, radius, radius);
        }

        g2.dispose();

     
        super.paintComponent(g);
    }
}
