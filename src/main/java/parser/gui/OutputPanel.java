package parser.gui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;

public class OutputPanel extends JPanel {
    private static final String LINK_ACTION = "parser.errorAction";
    private final JTextPane textPane;

    public OutputPanel() {
        setLayout(new BorderLayout());
        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setFont(new Font("Consolas", Font.PLAIN, 12));
        textPane.setBackground(new Color(245, 245, 245));

        MouseAdapter links = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                Runnable action = actionAt(event.getPoint());
                if (SwingUtilities.isLeftMouseButton(event) && action != null) action.run();
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                boolean link = actionAt(event.getPoint()) != null;
                textPane.setCursor(Cursor.getPredefinedCursor(link ? Cursor.HAND_CURSOR : Cursor.TEXT_CURSOR));
                textPane.setToolTipText(link ? "Перейти к ошибке в исходном тексте" : null);
            }
        };
        textPane.addMouseListener(links);
        textPane.addMouseMotionListener(links);

        JScrollPane scroll = new JScrollPane(textPane);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        add(scroll, BorderLayout.CENTER);
    }

    public void append(String msg) {
        append(msg, Color.BLACK, null);
    }

    public void appendError(String msg, int errorPos, Runnable onClick) {
        append(msg, Color.RED, errorPos >= 0 ? onClick : null);
    }

    private void append(String msg, Color color, Runnable onClick) {
        StyledDocument doc = textPane.getStyledDocument();
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        if (onClick != null) {
            StyleConstants.setUnderline(style, true);
            style.addAttribute(LINK_ACTION, onClick);
        }
        try {
            doc.insertString(doc.getLength(), msg, style);
        } catch (BadLocationException ex) {
            throw new IllegalStateException("Не удалось обновить результаты анализа", ex);
        }
    }

    private Runnable actionAt(Point point) {
        int position = textPane.viewToModel2D(point);
        StyledDocument doc = textPane.getStyledDocument();
        if (position < 0 || position >= doc.getLength()) return null;
        try {
            Rectangle2D bounds = textPane.modelToView2D(position);
            if (bounds == null || point.y < bounds.getY() || point.y >= bounds.getMaxY()) return null;
        } catch (BadLocationException ex) {
            return null;
        }
        Object action = doc.getCharacterElement(position).getAttributes().getAttribute(LINK_ACTION);
        return action instanceof Runnable callback ? callback : null;
    }

    public void clear() {
        textPane.setText("");
        textPane.setToolTipText(null);
        textPane.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
    }
}
