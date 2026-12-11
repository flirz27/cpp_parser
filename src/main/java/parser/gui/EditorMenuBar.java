package parser.gui;

import javax.swing.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

public class EditorMenuBar extends JMenuBar {

    public EditorMenuBar(Runnable onNew, Runnable onOpen, Runnable onSave,
                         Runnable onSaveAs, Runnable onExit,
                         Runnable onUndo, Runnable onRedo,
                         Runnable onCut, Runnable onCopy,
                         Runnable onPaste, Runnable onDelete, Runnable onSelectAll,
                         Runnable onRun, Runnable onHelp, Runnable onAbout) {

        JMenu file = new JMenu("Файл");
        file.setMnemonic(KeyEvent.VK_F);
        file.add(item("Создать",      KeyEvent.VK_N, ctrl(KeyEvent.VK_N), onNew, EditorIcon.NEW));
        file.add(item("Открыть",      KeyEvent.VK_O, ctrl(KeyEvent.VK_O), onOpen, EditorIcon.OPEN));
        file.add(item("Сохранить",    KeyEvent.VK_S, ctrl(KeyEvent.VK_S), onSave, EditorIcon.SAVE));
        file.add(item("Сохранить как", 0, ctrlShift(KeyEvent.VK_S), onSaveAs, EditorIcon.SAVE));
        file.addSeparator();
        file.add(item("Выход", KeyEvent.VK_X, altF4(), onExit, EditorIcon.EXIT));

        JMenu edit = new JMenu("Правка");
        edit.setMnemonic(KeyEvent.VK_E);
        edit.add(item("Отменить",    KeyEvent.VK_U, ctrl(KeyEvent.VK_Z), onUndo, EditorIcon.UNDO));
        edit.add(item("Повторить",   KeyEvent.VK_R, ctrl(KeyEvent.VK_Y), onRedo, EditorIcon.REDO));
        edit.addSeparator();
        edit.add(item("Вырезать",    KeyEvent.VK_T, ctrl(KeyEvent.VK_X), onCut, EditorIcon.CUT));
        edit.add(item("Копировать",  KeyEvent.VK_C, ctrl(KeyEvent.VK_C), onCopy, EditorIcon.COPY));
        edit.add(item("Вставить",    KeyEvent.VK_P, ctrl(KeyEvent.VK_V), onPaste, EditorIcon.PASTE));
        edit.add(item("Удалить",     KeyEvent.VK_D, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), onDelete, EditorIcon.DELETE));
        edit.addSeparator();
        edit.add(item("Выделить все", KeyEvent.VK_A, ctrl(KeyEvent.VK_A), onSelectAll, EditorIcon.SELECT_ALL));

        JMenu text = new JMenu("Текст");
        text.setMnemonic(KeyEvent.VK_T);
        for (String s : new String[]{
            "Постановка задачи", "Грамматика", "Классификация грамматики",
            "Метод анализа", "Тестовый пример", "Список литературы",
            "Исходный код программы"
        }) {
            JMenuItem mi = new JMenuItem(s);
            mi.addActionListener(e -> JOptionPane.showMessageDialog(null,
                "Раздел: " + s + "\n(будет заполнено позже)",
                s, JOptionPane.INFORMATION_MESSAGE));
            text.add(mi);
        }

        JMenu run = new JMenu("Пуск");
        run.setMnemonic(KeyEvent.VK_P);
        run.add(item("Запустить анализатор", KeyEvent.VK_R,
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), onRun, EditorIcon.RUN));

        JMenu help = new JMenu("Справка");
        help.setMnemonic(KeyEvent.VK_H);
        help.add(item("Вызов справки", KeyEvent.VK_H,
                KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), onHelp, EditorIcon.HELP));
        help.addSeparator();
        help.add(new JMenuItem(new AbstractAction("О программе", EditorIcon.ABOUT.atSize(16)) {
            public void actionPerformed(java.awt.event.ActionEvent e) { onAbout.run(); }
        }));

        add(file); add(edit); add(text); add(run); add(help);
    }

    private JMenuItem item(String text, int mnemonic, KeyStroke accel, Runnable action, EditorIcon icon) {
        JMenuItem mi = new JMenuItem(text, mnemonic);
        mi.setIcon(icon.atSize(16));
        if (accel != null) mi.setAccelerator(accel);
        mi.addActionListener(e -> action.run());
        return mi;
    }

    private static KeyStroke ctrl(int k) {
        return KeyStroke.getKeyStroke(k, InputEvent.CTRL_DOWN_MASK);
    }
    private static KeyStroke ctrlShift(int k) {
        return KeyStroke.getKeyStroke(k, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    }
    private static KeyStroke altF4() {
        return KeyStroke.getKeyStroke(KeyEvent.VK_F4, InputEvent.ALT_DOWN_MASK);
    }
}
