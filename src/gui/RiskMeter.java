package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import model.RiskLevel;


public class RiskMeter extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int SEGMENTS = 5;

    private RiskLevel level;

    public RiskMeter() {
        setPreferredSize(new Dimension(200, 18));
        // Without a maximum size, BoxLayout stretches the meter
        // vertically and the segments become tall blocks.
        setMaximumSize(new Dimension(200, 18));
        setOpaque(false);
    }

    public void setLevel(RiskLevel level) {
        this.level = level;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // The meter sits on the coloured verdict panel (green, orange,
        // red or grey), so filled segments are white and empty ones
        // translucent white. Painting them in the level colour would
        // make them invisible on the panel of the same colour.
        //   LOW = 1 of 5, MEDIUM = 3 of 5, HIGH = 5 of 5,
        //   NOT_VERIFIED = 0 of 5.
        int filled = 0;

        if (level == RiskLevel.LOW) {
            filled = 1;
        } else if (level == RiskLevel.MEDIUM) {
            filled = 3;
        } else if (level == RiskLevel.HIGH) {
            filled = 5;
        }

        int gap = 5;
        int width = (getWidth() - gap * (SEGMENTS - 1)) / SEGMENTS;
        int height = getHeight();

        for (int i = 0; i < SEGMENTS; i++) {
            int x = i * (width + gap);
            if (i < filled) {
                g2.setColor(Color.WHITE);
            } else {
                g2.setColor(new Color(255, 255, 255, 70));
            }
            g2.fillRoundRect(x, 2, width, height - 4, 5, 5);
        }

        g2.dispose();
    }
}
