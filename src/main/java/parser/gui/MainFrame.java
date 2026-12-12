package parser.gui;

import parser.analysis.AnalysisResult;
import parser.analysis.Analyzer;
import parser.analysis.Diagnostic;
import parser.model.Document;
import parser.util.FileUtils;
import javax.swing.*;
import javax.swing.event.UndoableEditListener;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.File;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

public class MainFrame extends JFrame {
    private final Document document = new Document();
    private final UndoManager undoManager = new UndoManager();

    private final EditorPanel editor = new EditorPanel();
    private final OutputPanel output = new OutputPanel();
    private final StatusBar statusBar = new StatusBar();
    
    private UndoableEditListener undoListener;
    private SwingWorker<AnalysisResult, Void> analysisWorker;
    private long textRevision;
    private JDialog documentationDialog;
    private ProjectDocumentationPanel documentationPanel;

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
            textRevision++;
            if (analysisWorker != null) {
                analysisWorker.cancel(true);
                analysisWorker = null;
            }
            output.clear();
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
                this::runAnalyzer, this::showHelp, this::showAbout, this::showDocumentation));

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
        if (analysisWorker != null) analysisWorker.cancel(true);
        String source = editor.getText();
        long revision = textRevision;
        output.clear();
        output.append("=== Анализ текста ===\n");
        statusBar.setMessage("Выполняется анализ...");
        analysisWorker = new SwingWorker<>() {
            @Override
            protected AnalysisResult doInBackground() {
                return new Analyzer().analyze(source);
            }

            @Override
            protected void done() {
                if (analysisWorker != this) return;
                analysisWorker = null;
                if (isCancelled() || revision != textRevision) return;
                try {
                    showAnalysisResult(get());
                } catch (CancellationException ignored) {
                    // A newer run or an edit superseded this analysis.
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    statusBar.setMessage("Анализ прерван");
                } catch (ExecutionException ex) {
                    output.appendError("Не удалось выполнить анализ: " + ex.getCause() + "\n", -1, null);
                    statusBar.setMessage("Не удалось выполнить анализ");
                }
            }
        };
        analysisWorker.execute();
    }

    private void showAnalysisResult(AnalysisResult result) {
        if (result.isSuccess()) {
            output.append("Синтаксических ошибок не обнаружено.\n");
            output.append("Операторов if: " + result.ifCount() + "; присваиваний: "
                    + result.assignmentCount() + "; токенов: " + (result.tokens().size() - 1) + ".\n");
            statusBar.setMessage("Анализ завершён: текст корректен");
        } else {
            for (Diagnostic error : result.diagnostics()) {
                output.appendError(error.displayText() + "\n", error.token().startOffset(),
                        () -> editor.selectRange(error.token().startOffset(), error.token().endOffset()));
            }
            output.append("Обнаружено ошибок: " + result.diagnostics().size() + ".\n");
            output.append("Нажмите на сообщение, чтобы перейти к ошибке.\n");
            statusBar.setMessage("Анализ завершён: ошибок " + result.diagnostics().size());
        }
    }

    private void showDocumentation(DocumentationSection section) {
        if (documentationDialog == null) {
            documentationPanel = new ProjectDocumentationPanel();
            documentationDialog = new JDialog(this, "Текст проекта", false);
            documentationDialog.setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
            documentationDialog.setContentPane(documentationPanel);
            documentationDialog.setSize(1050, 740);
            documentationDialog.setMinimumSize(new Dimension(760, 480));
            documentationDialog.setLocationRelativeTo(this);
            documentationDialog.getRootPane().registerKeyboardAction(
                    e -> documentationDialog.setVisible(false),
                    KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        documentationPanel.showSection(section);
        documentationDialog.setVisible(true);
        documentationDialog.toFront();
    }

    private void showHelp() {
        JEditorPane ep = new JEditorPane("text/html",
            "<h2>Справка</h2><ul>" +
            "<li>Ctrl+N - Создать</li><li>Ctrl+O - Открыть</li><li>Ctrl+S - Сохранить</li>" +
            "<li>Ctrl+Z / Ctrl+Y - Отменить / Повторить</li><li>F5 - Запустить анализатор</li><li>F1 - Справка</li></ul>" +
            "<h3>Входной язык</h3><p>if и if-else с обязательными блоками { }. " +
            "Условия: сравнения, true/false, связки &amp;&amp; и ||. " +
            "В блоках: присваивания с именами, целыми числами и операциями + и -.</p>" +
            "<pre>if (x &gt; 0) { y = x - 1; } else { y = 0; }</pre>" +
            "<p>После ошибки анализ продолжается с восстановлением по методу Айронса. " +
            "Нажмите на красное сообщение для перехода к ошибке. " +
            "После изменения текста запустите проверку снова.</p>");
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
