package parser.gui;

import parser.util.SyntaxHighlighter;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

public class EditorPanel extends JPanel {
    private final JTextPane textPane;
    private final SyntaxHighlighter highlighter;
    private final JTextArea lineNumbers;
    private Runnable onModify;
    private Runnable highlightCallback;
    
    private final Timer highlightTimer;

    public EditorPanel() {
        setLayout(new BorderLayout());

        textPane = new JTextPane();
        textPane.setFont(new Font("Consolas", Font.PLAIN, 14));
        textPane.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { onChange(); }
            public void removeUpdate(DocumentEvent e) { onChange(); }
            public void changedUpdate(DocumentEvent e) {}
        });

        highlighter = new SyntaxHighlighter(textPane);

        highlightTimer = new Timer(300, e -> {
            if (highlightCallback != null) {
                highlightCallback.run();
            } else {
                doHighlight();
            }
        });
        highlightTimer.setRepeats(false);

        lineNumbers = new JTextArea("1");
        lineNumbers.setFont(new Font("Consolas", Font.PLAIN, 14));
        lineNumbers.setBackground(new Color(240, 240, 240));
        lineNumbers.setEditable(false);
        lineNumbers.setMargin(new Insets(0, 5, 0, 5));

        JScrollPane scroll = new JScrollPane(textPane);
        scroll.setRowHeaderView(lineNumbers);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        add(scroll, BorderLayout.CENTER);
    }

    private void onChange() {
        updateLineNumbers();
        if (onModify != null) onModify.run();
        highlightTimer.restart();
    }

    private void updateLineNumbers() {
        int lines = textPane.getDocument().getDefaultRootElement().getElementCount();
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lines; i++) sb.append(i).append("\n");
        lineNumbers.setText(sb.toString());
    }

    public JTextPane getTextPane() { return textPane; }
    public String getText() { return textPane.getText(); }
    
    public void setText(String text) {
        textPane.setText(text);
        highlightTimer.restart();
    }
    
    public void setOnModify(Runnable r) { this.onModify = r; }
    
    public void setHighlightCallback(Runnable callback) {
        this.highlightCallback = callback;
    }
    
    public void doHighlight() {
        highlighter.highlight();
    }
    
    public void scheduleHighlight() {
        highlightTimer.restart();
    }
    
    public void goToPosition(int pos) {
        textPane.setCaretPosition(Math.max(0, Math.min(pos, textPane.getDocument().getLength())));
        textPane.requestFocusInWindow();
    }

    public void selectRange(int start, int end) {
        goToPosition(start);
        textPane.moveCaretPosition(Math.max(0, Math.min(end, textPane.getDocument().getLength())));
    }
}
