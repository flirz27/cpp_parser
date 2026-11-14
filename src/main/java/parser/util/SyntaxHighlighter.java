package parser.util;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SyntaxHighlighter {
    private final JTextPane pane;
    
    private final Set<String> keywords = Set.of(
        "class", "struct", "enum", "union", "namespace", "template", "typedef", "using",
        "typename", "concept", "requires",
        
        "int", "char", "bool", "float", "double", "void", "long", "short", 
        "unsigned", "signed", "wchar_t", "char8_t", "char16_t", "char32_t",
        "size_t", "ptrdiff_t", "nullptr_t",
        
        "const", "volatile", "static", "extern", "auto", "register", "mutable",
        "inline", "virtual", "explicit", "friend", "constexpr", "consteval",
        "constinit", "thread_local",
        
        "if", "else", "for", "while", "do", "switch", "case", "default",
        "break", "continue", "return", "goto",
        
        "new", "delete", "this", "sizeof", "typeid", 
        "dynamic_cast", "static_cast", "const_cast", "reinterpret_cast",
        
        "public", "private", "protected",
        
        "try", "catch", "throw", "noexcept",
        
        "template", "typename", "concept", "requires",
        
        "true", "false", "nullptr", "NULL"
    );

    private static final Color KEYWORD_COLOR = new Color(0, 0, 180);
    private static final Color STRING_COLOR  = new Color(0, 128, 0);
    private static final Color CHAR_COLOR    = new Color(0, 128, 128);
    private static final Color COMMENT_COLOR = new Color(128, 128, 128);
    private static final Color PREPROC_COLOR = new Color(128, 0, 128);

    public SyntaxHighlighter(JTextPane pane) {
        this.pane = pane;
    }

    public void highlight() {
        StyledDocument doc = pane.getStyledDocument();
        String text;
        try {
            text = doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            return;
        }

        int[] colors = new int[text.length()];
        Arrays.fill(colors, 0);

        paintMatches(text, colors, Pattern.compile("^\\s*#\\w+.*$", Pattern.MULTILINE), PREPROC_COLOR);
        
        paintMatches(text, colors, Pattern.compile("/\\*[\\s\\S]*?\\*/"), COMMENT_COLOR);
        
        paintMatches(text, colors, Pattern.compile("//[^\\n]*"), COMMENT_COLOR);
        
        paintMatches(text, colors, Pattern.compile("\"([^\"\\\\]|\\\\.)*\""), STRING_COLOR);
        
        paintMatches(text, colors, Pattern.compile("'([^'\\\\]|\\\\.)*'"), CHAR_COLOR);
        
        for (String kw : keywords) {
            paintMatches(text, colors, Pattern.compile("\\b" + kw + "\\b"), KEYWORD_COLOR);
        }

        try {
            int len = text.length();
            int i = 0;
            while (i < len) {
                int currentColor = colors[i];
                int j = i + 1;
                while (j < len && colors[j] == currentColor) j++;

                Color c = (currentColor == 0) ? Color.BLACK : new Color(currentColor);
                Style style = doc.getStyle("c_" + currentColor);
                if (style == null) {
                    style = doc.addStyle("c_" + currentColor, null);
                    StyleConstants.setForeground(style, c);
                    StyleConstants.setBold(style, c.equals(KEYWORD_COLOR));
                }
                doc.setCharacterAttributes(i, j - i, style, false);
                i = j;
            }
        } catch (Exception ignored) {
        }
    }

    private void paintMatches(String text, int[] colors, Pattern pattern, Color color) {
        Matcher m = pattern.matcher(text);
        int rgb = color.getRGB();
        while (m.find()) {
            for (int i = m.start(); i < m.end(); i++) {
                if (colors[i] == 0) {
                    colors[i] = rgb;
                }
            }
        }
    }
}