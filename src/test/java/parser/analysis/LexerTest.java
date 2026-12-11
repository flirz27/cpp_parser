package parser.analysis;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;
import static parser.analysis.TokenType.*;

public class LexerTest {
    @Test
    public void recognizesWholeWordsAndLongestSupportedSigns() {
        List<Token> tokens = new Lexer("if ifx If _x2 true false else >= > <= < == = != && || + -").tokenize();
        assertEquals(List.of(IF, ID, ID, ID, TRUE, FALSE, ELSE, GE, GT, LE, LT, EQ, ASSIGN, NE,
                        AND, OR, PLUS, MINUS, EOF), tokens.stream().map(Token::type).toList());
        assertEquals("ifx", tokens.get(1).lexeme());
        assertEquals("_x2", tokens.get(3).lexeme());
    }

    @Test
    public void preservesOffsetsAcrossCrLfAndTabs() {
        String source = "\r\nif (true) {\r\n\tvalue = @;\r\n}";
        Diagnostic error = new Analyzer().analyze(source).diagnostic().orElseThrow();
        assertEquals(Diagnostic.Phase.LEXICAL, error.phase());
        assertEquals(source.indexOf('@'), error.token().startOffset());
        assertEquals(3, error.token().line());
        assertEquals(10, error.token().column());
    }

    @Test
    public void reportsFullUtf16RangeForNonAsciiCodePoint() {
        String source = "if (true) { x = 🦀; }";
        Diagnostic error = new Analyzer().analyze(source).diagnostic().orElseThrow();
        assertEquals("🦀", error.token().lexeme());
        assertEquals(2, error.token().endOffset() - error.token().startOffset());
        assertEquals(source.indexOf("🦀") + 1, error.token().column());
    }

    @Test
    public void malformedNumbersAreNotSplitIntoLegalTokens() {
        for (String number : List.of("01", "00", "0x10", "0b10", "1.5", "1e-3", "12abc", "12u", "1_2", "1'000")) {
            Diagnostic error = new Analyzer().analyze("if (true) { x = " + number + "; }").diagnostic().orElseThrow();
            assertEquals(number, Diagnostic.Phase.LEXICAL, error.phase());
            assertEquals(number, error.token().lexeme());
        }
    }

    @Test
    public void unsupportedCompoundPunctuatorsAreNotSplit() {
        for (String sign : List.of("++", "--", "+=", "-=", "*=", "/=", "%=", "<<", ">>", "<<=", ">>=", "->", "::", "&=")) {
            Diagnostic error = new Analyzer().analyze("if (x " + sign + " 1) {}").diagnostic().orElseThrow();
            assertEquals(sign, Diagnostic.Phase.LEXICAL, error.phase());
            assertEquals(sign, error.token().lexeme());
        }
    }

    @Test
    public void rejectsReservedWordsAsVariableNames() {
        for (String word : List.of("int", "while", "return", "bool", "static_cast", "and", "or", "not", "nullptr")) {
            Diagnostic error = new Analyzer().analyze("if (true) { " + word + " = 1; }").diagnostic().orElseThrow();
            assertEquals(word, Diagnostic.Phase.LEXICAL, error.phase());
            assertEquals(word, error.token().lexeme());
        }
    }

    @Test
    public void signIsSeparateAndWhitespaceDoesNotMergeMinuses() {
        List<Token> tokens = new Lexer("1 - -2 + 0").tokenize();
        assertEquals(List.of(INTEGER, MINUS, MINUS, INTEGER, PLUS, INTEGER, EOF),
                tokens.stream().map(Token::type).toList());
        assertTrue(new Analyzer().analyze("if (true) { x = x - -2; }").isSuccess());
        assertFalse(new Analyzer().analyze("if (true) { x = x--2; }").isSuccess());
    }

    @Test
    public void unsupportedCommentsHaveTheirOwnDiagnostic() {
        for (String comment : List.of("// text", "/* text */")) {
            Diagnostic error = new Analyzer().analyze("if (true) {} " + comment).diagnostic().orElseThrow();
            assertEquals(Diagnostic.Phase.LEXICAL, error.phase());
            assertTrue(error.message().contains("Комментарии"));
        }
    }
}
