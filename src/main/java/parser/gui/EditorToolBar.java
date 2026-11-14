package parser.gui;

import javax.swing.*;
import java.awt.event.ActionListener;

public class EditorToolBar extends JToolBar {
    public EditorToolBar(Runnable onNew, Runnable onOpen, Runnable onSave,
                         Runnable onUndo, Runnable onRedo,
                         Runnable onCopy, Runnable onCut, Runnable onPaste,
                         Runnable onRun, Runnable onHelp, Runnable onAbout) {
        setFloatable(false);
        add(btn("Новый",   onNew));
        add(btn("Открыть", onOpen));
        add(btn("Сохранить", onSave));
        addSeparator();
        add(btn("Отменить", onUndo));
        add(btn("Повторить", onRedo));
        addSeparator();
        add(btn("Копировать", onCopy));
        add(btn("Вырезать", onCut));
        add(btn("Вставить", onPaste));
        addSeparator();
        add(btn("Запуск", onRun));
        addSeparator();
        add(btn("Справка", onHelp));
        add(btn("О программе", onAbout));
    }

    private JButton btn(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setFocusable(false);
        b.addActionListener(e -> action.run());
        return b;
    }
}