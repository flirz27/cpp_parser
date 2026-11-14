package parser.gui;

import parser.model.Document;
import parser.util.FileUtils;
import javax.swing.*;
import javax.swing.event.UndoableEditListener;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.File;

public class MainFrame extends JFrame {
    private final Document document = new Document();
    private final UndoManager undoManager = new UndoManager();

    private final EditorPanel editor = new EditorPanel();
    private final OutputPanel output = new OutputPanel();
    private final StatusBar statusBar = new StatusBar();
    
    private UndoableEditListener undoListener;

    public MainFrame() {
        setTitle("Compiler");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1000, 700);
        setMinimumSize(new Dimension(600, 400));
        setLocationRelativeTo(null);

        undoListener = e -> undoManager.addEdit(e.getEdit());
        editor.getTextPane().getDocument().addUndoableEditListener(undoListener);
        
        undoManager.discardAllEdits();

        editor.setHighlightCallback(() -> {
            editor.getTextPane().getDocument().removeUndoableEditListener(undoListener);
            try {
                editor.doHighlight();
            } finally {
                editor.getTextPane().getDocument().addUndoableEditListener(undoListener);
            }
        });

        editor.setOnModify(() -> {
            document.setModified(true);
            updateTitle();
        });

        setLayout(new BorderLayout());

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editor, output);
        split.setDividerLocation(450);
        split.setResizeWeight(0.7);

        add(new EditorToolBar(this::newFile, this::openFile, this::saveFile,
                this::undo, this::redo,
                () -> editor.getTextPane().copy(),
                () -> editor.getTextPane().cut(),
                () -> editor.getTextPane().paste(),
                this::runAnalyzer, this::showHelp, this::showAbout), BorderLayout.NORTH);

        add(split, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);

        setJMenuBar(new EditorMenuBar(
                this::newFile, this::openFile, this::saveFile, this::saveFileAs, this::exit,
                this::undo, this::redo,
                () -> editor.getTextPane().cut(),
                () -> editor.getTextPane().copy(),
                () -> editor.getTextPane().paste(),
                () -> editor.getTextPane().replaceSelection(""),
                () -> editor.getTextPane().selectAll(),
                this::runAnalyzer, this::showHelp, this::showAbout));

        editor.getTextPane().addCaretListener(e -> {
            int pos = editor.getTextPane().getCaretPosition();
            int line = editor.getTextPane().getDocument().getDefaultRootElement().getElementIndex(pos) + 1;
            int col = pos - editor.getTextPane().getDocument().getDefaultRootElement().getElement(line - 1).getStartOffset() + 1;
            statusBar.setPosition(line, col);
        });

        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent e) { exit(); }
        });
    }

    private void newFile() {
        if (!confirmSave()) return;
        editor.setText("");
        document.setFile(null);
        document.setModified(false);
        updateTitle();
    }

    private void openFile() {
        if (!confirmSave()) return;
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File f = fc.getSelectedFile();
                editor.setText(FileUtils.read(f.toPath()));
                document.setFile(f);
                document.setModified(false);
                updateTitle();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage(), "Открытие", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveFile() {
        if (document.getFile() == null) saveFileAs();
        else doSave(document.getFile());
    }

    private void saveFileAs() {
        JFileChooser fc = new JFileChooser();
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            document.setFile(fc.getSelectedFile());
            doSave(document.getFile());
        }
    }

    private void doSave(File f) {
        try {
            FileUtils.write(f.toPath(), editor.getText());
            document.setModified(false);
            updateTitle();
            statusBar.setMessage("Сохранено: " + f.getName());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка сохранения: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean confirmSave() {
        if (!document.isModified()) return true;
        int r = JOptionPane.showConfirmDialog(this, "Сохранить изменения?", "Сохранение", JOptionPane.YES_NO_CANCEL_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            saveFile();
            return !document.isModified();
        }
        return r != JOptionPane.CANCEL_OPTION;
    }

    private void exit() {
        if (confirmSave()) {
            dispose();
            System.exit(0);
        }
    }

    private void undo() { 
        if (undoManager.canUndo()) {
            undoManager.undo();
            editor.scheduleHighlight();
        }
    }
    
    private void redo() { 
        if (undoManager.canRedo()) {
            undoManager.redo();
            editor.scheduleHighlight();
        }
    }

    private void runAnalyzer() {
        output.clear();
        output.append("=== Анализ текста ===\n");
        output.append("Текст успешно проанализирован.\n");
    }

    private void showHelp() {
        JEditorPane ep = new JEditorPane("text/html",
            "<h2>Справка</h2><ul>" +
            "<li>Ctrl+N - Создать</li><li>Ctrl+O - Открыть</li><li>Ctrl+S - Сохранить</li>" +
            "<li>Ctrl+Z / Ctrl+Y - Отменить / Повторить</li><li>F5 - Запустить анализатор</li><li>F1 - Справка</li></ul>");
        ep.setEditable(false);
        JDialog d = new JDialog(this, "Справка", true);
        d.setSize(500, 400);
        d.setLocationRelativeTo(this);
        d.add(new JScrollPane(ep));
        d.setVisible(true);
    }

    private void showAbout() {
        JOptionPane.showMessageDialog(this, "Compiler v1.0", "О программе", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateTitle() {
        String name = document.getTitle();
        String mark = document.isModified() ? " *" : "";
        setTitle(name + mark + " - Compiler");
    }
}
