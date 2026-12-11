package parser.gui;

import javax.swing.*;
import java.awt.Insets;

public class EditorToolBar extends JToolBar {
    public EditorToolBar(Runnable onNew, Runnable onOpen, Runnable onSave,
                         Runnable onUndo, Runnable onRedo,
                         Runnable onCopy, Runnable onCut, Runnable onPaste,
                         Runnable onRun, Runnable onHelp, Runnable onAbout) {
        setFloatable(false);
        add(btn("Новый", EditorIcon.NEW, "Создать файл (Ctrl+N)", onNew));
        add(btn("Открыть", EditorIcon.OPEN, "Открыть файл (Ctrl+O)", onOpen));
        add(btn("Сохранить", EditorIcon.SAVE, "Сохранить файл (Ctrl+S)", onSave));
        addSeparator();
        add(btn("Отменить", EditorIcon.UNDO, "Отменить (Ctrl+Z)", onUndo));
        add(btn("Повторить", EditorIcon.REDO, "Повторить (Ctrl+Y)", onRedo));
        addSeparator();
        add(btn("Копировать", EditorIcon.COPY, "Копировать (Ctrl+C)", onCopy));
        add(btn("Вырезать", EditorIcon.CUT, "Вырезать (Ctrl+X)", onCut));
        add(btn("Вставить", EditorIcon.PASTE, "Вставить (Ctrl+V)", onPaste));
        addSeparator();
        add(btn("Запуск", EditorIcon.RUN, "Запустить анализатор (F5)", onRun));
        addSeparator();
        add(btn("Справка", EditorIcon.HELP, "Вызов справки (F1)", onHelp));
        add(btn("О программе", EditorIcon.ABOUT, "О программе", onAbout));
    }

    private JButton btn(String text, EditorIcon icon, String tooltip, Runnable action) {
        JButton b = new JButton(text, icon);
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setIconTextGap(4);
        b.setMargin(new Insets(6, 7, 5, 7));
        b.setToolTipText(tooltip);
        b.setFocusable(false);
        b.addActionListener(e -> action.run());
        return b;
    }
}
