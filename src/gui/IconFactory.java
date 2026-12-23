package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;

import javax.swing.Icon;


public final class IconFactory {

    private IconFactory() {
       
    }

    /** A small drawing instruction. */
    public interface Painter {
        void draw(Graphics2D g, int width, int height);
    }

    /** Builds an Icon of the given size. */
    private static Icon make(int size, Painter painter) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.translate(x, y);
                painter.draw(g, size, size);
                g.dispose();
            }
        };
    }

    /** Shield with a check mark - the logo of the application. */
    public static Icon shield(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            GeneralPath path = new GeneralPath();
            path.moveTo(w / 2f, 1.5f);
            path.lineTo(w - 2.5f, 4f);
            path.lineTo(w - 2.5f, h * 0.55f);
            path.quadTo(w - 3f, h - 4f, w / 2f, h - 1.5f);
            path.quadTo(3f, h - 4f, 2.5f, h * 0.55f);
            path.lineTo(2.5f, 4f);
            path.closePath();
            g.draw(path);

            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.drawLine((int) (w * 0.35f), (int) (h * 0.5f),
                    (int) (w * 0.47f), (int) (h * 0.62f));
            g.drawLine((int) (w * 0.47f), (int) (h * 0.62f),
                    (int) (w * 0.68f), (int) (h * 0.36f));
        });
    }

    /** Magnifying glass - single check. */
    public static Icon search(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.drawOval(2, 2, w - 8, h - 8);
            g.drawLine(w - 8, h - 8, w - 2, h - 2);
        });
    }

    /** Small table - batch CSV. */
    public static Icon table(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.drawRoundRect(2, 2, w - 4, h - 4, 3, 3);
            g.drawLine(2, 7, w - 2, 7);
            g.drawLine(2, (h / 2), w - 2, (h / 2));
            g.drawLine(8, 7, 8, h - 2);
        });
    }

    /** Arrow going into a tray - load file. */
    public static Icon upload(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.drawLine(w / 2, 3, w / 2, h - 8);
            g.drawLine(w / 2 - 4, 7, w / 2, 3);
            g.drawLine(w / 2 + 4, 7, w / 2, 3);
            g.drawLine(3, h - 7, 3, h - 2);
            g.drawLine(3, h - 2, w - 3, h - 2);
            g.drawLine(w - 3, h - 2, w - 3, h - 7);
        });
    }

    /** Play triangle - start scan. */
    public static Icon play(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            GeneralPath triangle = new GeneralPath();
            triangle.moveTo(4, 2.5);
            triangle.lineTo(w - 3, h / 2f);
            triangle.lineTo(4, h - 2.5);
            triangle.closePath();
            g.fill(triangle);
        });
    }

    /** Check mark. */
    public static Icon check(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.drawLine(3, h / 2, w / 2 - 1, h - 4);
            g.drawLine(w / 2 - 1, h - 4, w - 3, 4);
        });
    }

    /** Cross mark. */
    public static Icon cross(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.drawLine(4, 4, w - 4, h - 4);
            g.drawLine(w - 4, 4, 4, h - 4);
        });
    }

    /** Small dot used in the reasons list. */
    public static Icon dot(Color color, int size) {
        return make(size, (g, w, h) -> {
            g.setColor(color);
            g.fillOval(1, 1, w - 2, h - 2);
        });
    }
}
