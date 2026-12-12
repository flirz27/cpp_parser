package parser.gui;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.HyperlinkEvent;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;
import java.awt.BorderLayout;
import java.awt.Component;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

/** Offline HTML reader shared by all entries in the Text menu. */
final class ProjectDocumentationPanel extends JPanel {
    private static final String ROOT = "/project-docs/";
    private final JList<DocumentationSection> sections = new JList<>(DocumentationSection.values());
    private final JEditorPane page = new JEditorPane();

    ProjectDocumentationPanel() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        sections.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sections.setFixedCellHeight(36);
        sections.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                label.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                return label;
            }
        });
        sections.getAccessibleContext().setAccessibleName("Разделы проекта");

        HTMLEditorKit kit = new HTMLEditorKit();
        StyleSheet styles = new StyleSheet();
        styles.addStyleSheet(kit.getStyleSheet());
        try {
            styles.loadRules(new StringReader(readResource("style.css")), null);
        } catch (IOException ex) {
            throw new IllegalStateException("Не удалось загрузить оформление материалов проекта", ex);
        }
        kit.setStyleSheet(styles);
        page.setEditorKit(kit);
        page.setEditable(false);
        page.getAccessibleContext().setAccessibleName("Содержание раздела проекта");
        page.addHyperlinkListener(event -> {
            if (event.getEventType() == HyperlinkEvent.EventType.ACTIVATED) navigate(event.getDescription());
        });

        JScrollPane content = new JScrollPane(page);
        content.getVerticalScrollBar().setUnitIncrement(18);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(sections), content);
        split.setDividerLocation(245);
        split.setResizeWeight(0);
        add(split, BorderLayout.CENTER);
        sections.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && sections.getSelectedValue() != null) {
                displaySection(sections.getSelectedValue());
            }
        });
        showSection(DocumentationSection.TASK);
    }

    void showSection(DocumentationSection section) {
        if (sections.getSelectedValue() == section) displaySection(section);
        else sections.setSelectedValue(section, true);
    }

    private void displaySection(DocumentationSection section) {
        try {
            displayHtml(readResource(section.resource()));
        } catch (IOException ex) {
            displayError(ex);
        }
    }

    private void navigate(String target) {
        if (target == null) return;
        if (target.startsWith("#")) {
            page.scrollToReference(target.substring(1));
            return;
        }
        for (DocumentationSection section : DocumentationSection.values()) {
            if (section.resource().equals(target)) {
                showSection(section);
                return;
            }
        }
        if (target.startsWith("images/") && target.endsWith(".png") && !target.contains("..")) {
            try {
                var url = ProjectDocumentationPanel.class.getResource(ROOT + target);
                if (url == null) throw new IOException("Иллюстрация отсутствует в приложении: " + target);
                var image = ImageIO.read(url);
                if (image == null) throw new IOException("Не удалось прочитать иллюстрацию: " + target);
                DocumentationSection section = sections.getSelectedValue();
                displayHtml("<html><body><p><a href=\"" + section.resource()
                        + "\">Вернуться к разделу «" + escape(section.title())
                        + "»</a></p><h1>Иллюстрация из отчёта</h1><p><img src=\""
                        + escape(target) + "\" width=\"" + image.getWidth() + "\" height=\""
                        + image.getHeight() + "\" alt=\"Иллюстрация в исходном размере\"></p></body></html>");
            } catch (IOException ex) {
                displayError(ex);
            }
            return;
        }
        // Only Java files shipped with the application can be opened here.
        if (target.startsWith("source/parser/") && target.endsWith(".java") && !target.contains("..")) {
            try {
                String source = readResource(target);
                displayHtml("<html><body><p><a href=\"source.html\">К списку файлов</a></p><h1>"
                        + escape(target.substring("source/".length())) + "</h1><pre id=\"source-code\">"
                        + escape(source) + "</pre></body></html>");
            } catch (IOException ex) {
                displayError(ex);
            }
        }
    }

    private void displayHtml(String html) {
        HTMLDocument document = (HTMLDocument) page.getEditorKit().createDefaultDocument();
        document.setBase(ProjectDocumentationPanel.class.getResource(ROOT));
        page.setDocument(document);
        page.setText(html);
        page.setCaretPosition(0);
    }

    private void displayError(IOException error) {
        displayHtml("<html><body><h1>Не удалось открыть материал</h1><p>"
                + escape(error.getMessage()) + "</p></body></html>");
    }

    static String readResource(String relativePath) throws IOException {
        try (InputStream input = ProjectDocumentationPanel.class.getResourceAsStream(ROOT + relativePath)) {
            if (input == null) throw new IOException("Материал отсутствует в приложении: " + relativePath);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
