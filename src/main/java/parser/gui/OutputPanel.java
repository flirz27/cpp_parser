package parser.gui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;

public class OutputPanel extends JPanel {
    private final JTextPane textPane;

    public OutputPanel() {
        setLayout(new BorderLayout());
        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setFont(new Font("Consolas", Font.PLAIN, 12));
        textPane.setBackground(new Color(245, 245, 245));

        JScrollPane scroll = new JScrollPane(textPane);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        add(scroll, BorderLayout.CENTER);
    }

    public void append(String msg) {
        append(msg, Color.BLACK, null);
    }

    public void appendError(String msg, int errorPos, Runnable onClick) {
        append(msg, Color.RED, () -> {
            if (onClick != null) onClick.run();
        });
    }

    private void append(String msg, Color color, Runnable onClick) {
        StyledDocument doc = textPane.getStyledDocument();
        Style style = textPane.addStyle("s", null);
        StyleConstants.setForeground(style, color);
        try {
            int start = doc.getLength();
            doc.insertString(start, msg, style);
        } catch (BadLocationException ignored) {}
    }

    public void clear() { textPane.setText(""); }
}