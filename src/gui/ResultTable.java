package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import model.RiskLevel;

public class ResultTable extends JTable {

    private static final long serialVersionUID = 1L;

    private final int riskColumn;
    private final int matchColumn;
    private final int contentColumn;

    private int hoveredRow = -1;

    public ResultTable(DefaultTableModel model, int riskColumn,
                       int matchColumn, int contentColumn) {
        super(model);
        this.riskColumn = riskColumn;
        this.matchColumn = matchColumn;
        this.contentColumn = contentColumn;

        UiTheme.styleTable(this);

        // Status column just after the Match column. These two values are
        // only needed here, so they stay local variables.
        int expectedColumn = riskColumn - 1;
        int statusColumn = matchColumn + 1;

        // One badge renderer is enough: it is used for the four short columns.
        BadgeRenderer badge = new BadgeRenderer();
        for (int column : new int[] {expectedColumn, riskColumn,
                matchColumn, statusColumn}) {
            if (column >= 0 && column < getColumnCount()) {
                getColumnModel().getColumn(column).setCellRenderer(badge);
            }
        }

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                if (row != hoveredRow) {
                    hoveredRow = row;
                    repaint();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredRow = -1;
                repaint();
            }
        });
    }

    /**
     * True for the columns that are painted as small coloured badges.
     * Those columns choose their own text colour, so we must not
     * overwrite it with the normal dark text colour.
     */
    private boolean isBadgeColumn(int column) {
        return column == riskColumn
                || column == matchColumn
                || column == riskColumn - 1
                || column == matchColumn + 1;
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component c = super.prepareRenderer(renderer, row, column);

        boolean badge = isBadgeColumn(column);

        if (!isRowSelected(row)) {
            if (row == hoveredRow) {
                c.setBackground(new Color(0xEEF2FF));
            } else {
                c.setBackground(row % 2 == 0 ? Color.WHITE : UiTheme.ROW_ALT);
            }

            // A badge already picked its own colour (green, red, grey...).
            // Only normal cells get the standard dark text colour.
            if (!badge) {
                c.setForeground(UiTheme.TEXT);
            }
        }

        c.setFont(UiTheme.FONT);

        if (column == riskColumn) {
            c.setFont(UiTheme.FONT_BOLD);
        }

        // Long content is shortened and the full text goes into a tooltip.
        if (c instanceof JLabel && column == contentColumn) {
            JLabel label = (JLabel) c;
            String full = textAt(row, column);
            label.setText(UiTheme.shorten(full, 90));
            label.setToolTipText(full.isEmpty() ? null : full);
        }

        if (c instanceof JLabel && column != contentColumn) {
            ((JLabel) c).setBorder(new EmptyBorder(0, 10, 0, 10));
        }

        return c;
    }

    /** Reads a cell and never returns the word "null". */
    private String textAt(int row, int column) {
        Object value = getValueAt(row, column);
        return (value == null) ? "" : value.toString();
    }

    public void setColumnWidth(int column, int width) {
        getColumnModel().getColumn(column).setPreferredWidth(width);
    }

    /** Paints small coloured pills around the short values. */
    private static final class BadgeRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        private Color badgeFill;
        // An Icon cannot be serialized, so it is marked transient.
        private transient Icon badgeIcon;

        BadgeRenderer() {
            setHorizontalAlignment(CENTER);
            setOpaque(false); // the background is painted by hand
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected,
                    false, row, column);

            String text = (value == null) ? "" : value.toString();
            Color fill = null;
            Color foreground = UiTheme.TEXT;
            Icon icon = null;

            RiskLevel level = RiskLevel.fromLabel(text);
            boolean isRisk = level == RiskLevel.LOW
                    || level == RiskLevel.MEDIUM
                    || level == RiskLevel.HIGH;

            if (isRisk) {
                fill = UiTheme.colorForBg(level);
                foreground = UiTheme.colorFor(level);
            } else if (text.equalsIgnoreCase("Not Verified")
                    || text.equalsIgnoreCase("Waiting")) {
                fill = UiTheme.NOT_VERIFIED_BG;
                foreground = UiTheme.NOT_VERIFIED;
            } else if ("\u2713".equals(text) || text.equalsIgnoreCase("Done")) {
                fill = UiTheme.LOW_BG;
                foreground = UiTheme.LOW;
                if ("\u2713".equals(text)) {
                    icon = IconFactory.check(foreground, 13);
                }
            } else if ("\u2717".equals(text)) {
                fill = UiTheme.HIGH_BG;
                foreground = UiTheme.HIGH;
                icon = IconFactory.cross(foreground, 13);
            } else if ("\u2014".equals(text)) {
                text = "N/A";
                foreground = UiTheme.FAINT;
            }

            setText(icon == null ? text : "");
            setForeground(foreground);
            badgeFill = fill;
            badgeIcon = icon;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            // 1. Paint the row background: hover, zebra rows and selection.
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());

            // 2. Paint the coloured pill.
            if (badgeFill != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(badgeFill);
                int marginX = 6;
                int marginY = Math.max(3, (getHeight() - 26) / 2);
                g2.fillRoundRect(marginX, marginY,
                        getWidth() - 2 * marginX,
                        getHeight() - 2 * marginY, 10, 10);
                g2.dispose();
            }

            // 3. Paint the text.
            super.paintComponent(g);

            // 4. Paint the tick or the cross in the middle of the cell.
            if (badgeIcon != null) {
                badgeIcon.paintIcon(this, g,
                        (getWidth() - badgeIcon.getIconWidth()) / 2,
                        (getHeight() - badgeIcon.getIconHeight()) / 2);
            }
        }
    }
}
