package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import model.RiskLevel;


public class ReasonList extends JPanel {

    private static final long serialVersionUID = 1L;

    public ReasonList() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setEmpty();
    }

    /** Shows the placeholder message. */
    private void setEmpty() {
        removeAll();
        JLabel label = UiTheme.muted("No analysis yet. Check a URL or a message to see the reasons here.");
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(8, 4, 8, 4));
        add(label);
        revalidate();
        repaint();
    }

 
    public void setReasons(List<String> reasons, RiskLevel level) {
        if (reasons == null || reasons.isEmpty()) {
            setEmpty();
            return;
        }

        Color dot = UiTheme.colorFor(level);
        Color background = UiTheme.colorForBg(level);

        removeAll();

        for (String reason : reasons) {
            add(buildRow(reason == null ? "" : reason, dot, background));
            add(Box.createVerticalStrut(7));
        }

        add(Box.createVerticalGlue());
        revalidate();
        repaint();
    }

    /** Builds one reason card. */
    private JPanel buildRow(String text, Color dotColor, Color background) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(10, 0), 10);
        row.setFill(background);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel dot = new JLabel(IconFactory.dot(dotColor, 8));
        row.add(dot, BorderLayout.WEST);

        int lines = Math.max(1, Math.min(3, (text.length() / 75) + 1));
        JTextArea textArea = new JTextArea(lines, 40);
        textArea.setText(text);
        textArea.setEditable(false);
        textArea.setFocusable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setOpaque(false);
        textArea.setFont(UiTheme.FONT);
        textArea.setForeground(UiTheme.TEXT);
        row.add(textArea, BorderLayout.CENTER);

        return row;
    }
}
