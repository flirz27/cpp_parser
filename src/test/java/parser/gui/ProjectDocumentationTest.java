package parser.gui;

import org.junit.Test;
import parser.analysis.AnalysisResult;
import parser.analysis.Analyzer;

import javax.swing.*;
import javax.imageio.ImageIO;
import javax.swing.event.HyperlinkEvent;
import javax.swing.text.Element;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.HTML;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.*;

public class ProjectDocumentationTest {
    @Test
    public void textMenuNavigatesToEveryHtmlSection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ProjectDocumentationPanel panel = new ProjectDocumentationPanel();
            AtomicReference<DocumentationSection> selected = new AtomicReference<>();
            Runnable noop = () -> {};
            EditorMenuBar menu = new EditorMenuBar(noop, noop, noop, noop, noop, noop, noop,
                    noop, noop, noop, noop, noop, noop, noop, noop, section -> {
                        selected.set(section);
                        panel.showSection(section);
                    });
            JMenu text = menu.getMenu(2);
            assertEquals("Текст", text.getText());
            for (DocumentationSection section : DocumentationSection.values()) {
                text.getItem(section.ordinal()).doClick(0);
                assertEquals(section, selected.get());
                assertEquals(section.title(), page(panel).getDocument().getProperty("title"));
            }
        });
    }

    @Test
    public void localLinksAndCompleteJavaSourcesAreBundled() throws Exception {
        Pattern links = Pattern.compile("href=\"([^\"]+)\"");
        for (DocumentationSection section : DocumentationSection.values()) {
            String html = ProjectDocumentationPanel.readResource(section.resource());
            Matcher matcher = links.matcher(html);
            while (matcher.find()) {
                String target = matcher.group(1);
                if (target.startsWith("images/")) {
                    assertNotNull(target, ProjectDocumentationPanel.class.getResource("/project-docs/" + target));
                } else {
                    assertFalse(target, ProjectDocumentationPanel.readResource(target).isBlank());
                }
            }
        }
        String index = ProjectDocumentationPanel.readResource("source.html");
        Path root = Path.of(System.getProperty("basedir", "."), "src/main/java");
        try (var files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String relative = root.relativize(file).toString().replace('\\', '/');
                assertTrue(relative, index.contains("href=\"source/" + relative + "\""));
                assertEquals(relative, Files.readString(file, StandardCharsets.UTF_8),
                        ProjectDocumentationPanel.readResource("source/" + relative));
            }
        }
    }

    @Test
    public void reportImagesLoadRelativeToTheHtmlAndOpenAtTheirOriginalSize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                ProjectDocumentationPanel panel = new ProjectDocumentationPanel();
                int imageCount = 0;
                for (DocumentationSection section : new DocumentationSection[]{
                        DocumentationSection.METHOD, DocumentationSection.EXAMPLE}) {
                    panel.showSection(section);
                    JEditorPane page = page(panel);
                    HTMLDocument document = (HTMLDocument) page.getDocument();
                    for (HTMLDocument.Iterator image = document.getIterator(HTML.Tag.IMG);
                         image.isValid(); image.next()) {
                        String path = (String) image.getAttributes().getAttribute(HTML.Attribute.SRC);
                        var url = new java.net.URL(document.getBase(), path);
                        var pixels = ImageIO.read(url);
                        assertNotNull(path, pixels);
                        int width = Integer.parseInt((String) image.getAttributes().getAttribute(HTML.Attribute.WIDTH));
                        int height = Integer.parseInt((String) image.getAttributes().getAttribute(HTML.Attribute.HEIGHT));
                        assertTrue(path, width <= pixels.getWidth());
                        assertEquals(path, (double) pixels.getWidth() / pixels.getHeight(), (double) width / height, 0.01);
                        assertNotNull(path, image.getAttributes().getAttribute(HTML.Attribute.ALT));
                        activate(page, path);
                        HTMLDocument original = (HTMLDocument) page.getDocument();
                        var fullImage = original.getIterator(HTML.Tag.IMG);
                        assertTrue(fullImage.isValid());
                        assertEquals(path, fullImage.getAttributes().getAttribute(HTML.Attribute.SRC));
                        assertEquals(pixels.getWidth(), Integer.parseInt((String)
                                fullImage.getAttributes().getAttribute(HTML.Attribute.WIDTH)));
                        assertEquals(pixels.getHeight(), Integer.parseInt((String)
                                fullImage.getAttributes().getAttribute(HTML.Attribute.HEIGHT)));
                        activate(page, section.resource());
                        assertEquals(section.title(), page.getDocument().getProperty("title"));
                        imageCount++;
                    }
                }
                assertEquals(6, imageCount);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
    }

    @Test
    public void sourceLinksPreserveJavaTextAndReturnToIndex() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                ProjectDocumentationPanel panel = new ProjectDocumentationPanel();
                panel.showSection(DocumentationSection.SOURCE);
                JEditorPane page = page(panel);
                activate(page, "source/parser/analysis/RecoveryGrammar.java");
                String original = ProjectDocumentationPanel.readResource("source/parser/analysis/RecoveryGrammar.java");
                assertEquals(original.stripTrailing(), pre((HTMLDocument) page.getDocument(), "source-code").stripTrailing());
                activate(page, "source.html");
                assertEquals(DocumentationSection.SOURCE.title(), page.getDocument().getProperty("title"));
                activate(page, "grammar.html");
                assertEquals(DocumentationSection.GRAMMAR.title(), page.getDocument().getProperty("title"));
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
    }

    @Test
    public void documentedExamplesMatchTheCurrentAnalyzer() throws Exception {
        HTMLEditorKit kit = new HTMLEditorKit();
        HTMLDocument document = (HTMLDocument) kit.createDefaultDocument();
        kit.read(new StringReader(ProjectDocumentationPanel.readResource("example.html")), document, 0);
        AnalysisResult valid = new Analyzer().analyze(pre(document, "valid-example").strip());
        assertTrue(valid.diagnostics().toString(), valid.isSuccess());
        assertEquals(1, valid.ifCount());
        assertEquals(3, valid.assignmentCount());
        AnalysisResult invalid = new Analyzer().analyze(pre(document, "invalid-example").strip());
        assertFalse(invalid.isSuccess());
        assertEquals(3, invalid.diagnostics().size());
        assertEquals(2, invalid.ifCount());
        assertEquals(5, invalid.assignmentCount());
        int[][] positions = {{3, 5}, {4, 9}, {7, 1}};
        for (int i = 0; i < positions.length; i++) {
            assertEquals(positions[i][0], invalid.diagnostics().get(i).token().line());
            assertEquals(positions[i][1], invalid.diagnostics().get(i).token().column());
        }
    }

    private static JEditorPane page(ProjectDocumentationPanel panel) {
        JSplitPane split = (JSplitPane) panel.getComponent(0);
        return (JEditorPane) ((JScrollPane) split.getRightComponent()).getViewport().getView();
    }

    private static String pre(HTMLDocument document, String id) throws Exception {
        Element element = document.getElement(id);
        assertNotNull(id, element);
        return document.getText(element.getStartOffset(), element.getEndOffset() - element.getStartOffset());
    }

    private static void activate(JEditorPane page, String target) {
        HyperlinkEvent event = new HyperlinkEvent(page, HyperlinkEvent.EventType.ACTIVATED, null, target);
        for (var listener : page.getHyperlinkListeners()) listener.hyperlinkUpdate(event);
    }
}
