package parser.gui;

import org.junit.Test;

import javax.swing.*;
import javax.swing.text.StyleConstants;
import java.awt.Color;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class EditorComponentsTest {
    @Test
    public void editorStartsHighlightsAndSelectsErrorWithoutChangingText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorPanel editor = new EditorPanel();
            String source = "if (true) { x = 1; }";
            editor.setText(source);
            editor.doHighlight();
            assertEquals(source, editor.getText());
            assertEquals(new Color(0, 0, 180), StyleConstants.getForeground(
                    editor.getTextPane().getStyledDocument().getCharacterElement(0).getAttributes()));
            editor.selectRange(12, 13);
            assertEquals("x", editor.getTextPane().getSelectedText());
            editor.goToPosition(source.length() + 100);
            assertEquals(source.length(), editor.getTextPane().getCaretPosition());
        });
    }

    @Test
    public void errorLinksNavigateAndAreRemovedOnClear() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                OutputPanel panel = new OutputPanel();
                AtomicInteger clicks = new AtomicInteger();
                panel.append("Заголовок\n");
                panel.appendError("Ошибка в строке 1\n", 0, clicks::incrementAndGet);
                panel.append("Пояснение\n");
                JScrollPane scroll = (JScrollPane) panel.getComponent(0);
                JTextPane pane = (JTextPane) scroll.getViewport().getView();
                panel.setSize(900, 200);
                panel.doLayout(); scroll.doLayout(); scroll.getViewport().doLayout();
                pane.setSize(scroll.getViewport().getExtentSize());
                assertEquals(Color.BLACK, StyleConstants.getForeground(
                        pane.getStyledDocument().getCharacterElement(0).getAttributes()));
                assertEquals(Color.RED, StyleConstants.getForeground(
                        pane.getStyledDocument().getCharacterElement(10).getAttributes()));
                click(pane, 11);
                assertEquals(1, clicks.get());
                click(pane, pane.getText().indexOf("Пояснение") + 1);
                assertEquals(1, clicks.get());
                panel.clear();
                panel.append("Обычный результат\n");
                click(pane, 1);
                assertEquals(1, clicks.get());
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
    }

    private static void click(JTextPane pane, int offset) throws Exception {
        Rectangle2D location = pane.modelToView2D(offset);
        assertNotNull(location);
        pane.dispatchEvent(new MouseEvent(pane, MouseEvent.MOUSE_CLICKED, 1L, 0,
                (int) location.getX() + 1, (int) location.getY() + 2, 1, false, MouseEvent.BUTTON1));
    }
}
