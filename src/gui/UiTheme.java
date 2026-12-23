package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import model.RiskLevel;


public final class UiTheme {

    // ---- Colours -------------------------------------------------------
    public static final Color BACKGROUND = new Color(0xF4F6FB);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE6EAF2);
    public static final Color ROW_ALT = new Color(0xF9FBFE);
    public static final Color HEADER_BG = new Color(0xF1F5F9);
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color FAINT = new Color(0x94A3B8);

    public static final Color ACCENT = new Color(0x4F46E5);
    public static final Color ACCENT_DARK = new Color(0x3730A3);
    public static final Color ACCENT_LIGHT = new Color(0xEEF2FF);
    public static final Color CYAN = new Color(0x22D3EE);

    public static final Color SIDEBAR_TOP = new Color(0x0F172A);
    public static final Color SIDEBAR_BOTTOM = new Color(0x1E1B4B);
    public static final Color SIDEBAR_ACTIVE = new Color(0x312E81);
    public static final Color SIDEBAR_HOVER = new Color(0x1E293B);
    public static final Color SIDEBAR_TEXT = new Color(0xCBD5E1);

    public static final Color LOW = new Color(0x16A34A);
    public static final Color LOW_BG = new Color(0xDCFCE7);
    public static final Color MEDIUM = new Color(0xD97706);
    public static final Color MEDIUM_BG = new Color(0xFEF3C7);
    public static final Color HIGH = new Color(0xE11D48);
    public static final Color HIGH_BG = new Color(0xFFE4E6);
    public static final Color NOT_VERIFIED = new Color(0x64748B);
    public static final Color NOT_VERIFIED_BG = new Color(0xE2E8F0);

    // ---- Fonts ---------------------------------------------------------
    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_MICRO = new Font("Segoe UI", Font.BOLD, 10);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_HERO = new Font("Segoe UI", Font.BOLD, 30);

    private UiTheme() {
    
    }

   
    public static void install() {
        UIManager.put("Label.font", FONT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Button.font", FONT_BOLD);
        UIManager.put("TextField.font", FONT);
        UIManager.put("TextArea.font", FONT);
        UIManager.put("Table.font", FONT);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", ACCENT_LIGHT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.font", FONT_BOLD);
        UIManager.put("ScrollPane.background", CARD);
        UIManager.put("Viewport.background", BACKGROUND);
        UIManager.put("ProgressBar.background", new Color(0xE2E8F0));
        UIManager.put("ProgressBar.foreground", ACCENT);
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", FONT);
        UIManager.put("OptionPane.buttonFont", FONT_BOLD);
        UIManager.put("ToolTip.font", FONT);
        UIManager.put("FileChooser.font", FONT);
    }

    // ---- Risk colours --------------------------------------------------
    public static Color colorFor(RiskLevel level) {
        if (level == RiskLevel.LOW) {
            return LOW;
        }
        if (level == RiskLevel.MEDIUM) {
            return MEDIUM;
        }
        if (level == RiskLevel.HIGH) {
            return HIGH;
        }
        return NOT_VERIFIED;
    }

    public static Color colorForBg(RiskLevel level) {
        if (level == RiskLevel.LOW) {
            return LOW_BG;
        }
        if (level == RiskLevel.MEDIUM) {
            return MEDIUM_BG;
        }
        if (level == RiskLevel.HIGH) {
            return HIGH_BG;
        }
        return NOT_VERIFIED_BG;
    }

    // ---- Component factories -------------------------------------------
    /** A white rounded card with a light border, padding and a soft shadow. */
    public static RoundedPanel card(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(layout, 18);
        panel.setFill(CARD);
        panel.setLine(BORDER);
        panel.setShadow(true);
        panel.setBorder(new EmptyBorder(18, 20, 22, 20));
        return panel;
    }

    /** A simpler card, used for small statistic boxes. */
    public static RoundedPanel smallCard(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(layout, 14);
        panel.setFill(CARD);
        panel.setLine(BORDER);
        panel.setBorder(new EmptyBorder(12, 14, 12, 14));
        return panel;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL);
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_TITLE);
        label.setForeground(TEXT);
        return label;
    }

    /** A small uppercase caption, for example "RISK LEVEL". */
    public static JLabel caption(String text) {
        JLabel label = new JLabel(text.toUpperCase(Locale.ROOT));
        label.setFont(FONT_MICRO);
        label.setForeground(FAINT);
        return label;
    }

    public static JScrollPane scroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setBackground(CARD);
        return scroll;
    }

    /** A scroll pane without a border, used for a whole page. */
    public static JScrollPane pageScroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setViewportBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        return scroll;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(40);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setBackground(CARD);
        table.setForeground(TEXT);
        table.setSelectionBackground(ACCENT_LIGHT);
        table.setSelectionForeground(TEXT);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(10, 40));
        header.setDefaultRenderer(new HeaderRenderer());
    }

    /** Cuts a long text and adds "..." at the end. */
    public static String shorten(String text, int max) {
        if (text == null) {
            return "";
        }
        String clean = text.replace('\n', ' ').replace('\r', ' ').trim();
        if (clean.length() <= max) {
            return clean;
        }
        return clean.substring(0, max) + "...";
    }

    // ---- Renderers ------------------------------------------------------
    private static final class HeaderRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setOpaque(true);
            setBackground(HEADER_BG);
            setForeground(MUTED);
            setFont(FONT_BOLD);
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(0, 0, 1, 0, BORDER),
                    new EmptyBorder(0, 12, 0, 12)));
            return this;
        }
    }
}
