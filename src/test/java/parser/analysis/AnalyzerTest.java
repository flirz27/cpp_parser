package parser.analysis;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.CancellationException;

import static org.junit.Assert.*;
import static parser.analysis.TokenType.*;

public class AnalyzerTest {
    @Test
    public void reportsCountsForTheWholeProgram() {
        AnalysisResult result = new Analyzer().analyze(
                "if (x > 0) { y = x - 1; } else { y = 0; } if (false) { a = 2; }");
        assertTrue(result.isSuccess());
        assertEquals(2, result.ifCount());
        assertEquals(3, result.assignmentCount());
    }

    @Test
    public void givesTheExpectedTokensAtTheOriginalErrorPosition() {
        String source = "if (true) { x = 1 }";
        Diagnostic error = new Analyzer().analyze(source).diagnostic().orElseThrow();
        assertEquals(Diagnostic.Phase.SYNTAX, error.phase());
        assertEquals(List.of(PLUS, MINUS, SEMICOLON), error.expected());
        assertEquals(RBRACE, error.token().type());
        assertEquals(18, error.token().startOffset());
        assertEquals(19, error.token().endOffset());
        assertEquals(1, error.token().line());
        assertEquals(19, error.token().column());
        assertTrue(error.displayText().contains("строка 1, столбец 19"));
    }

    @Test
    public void missingBracePointsToZeroLengthEof() {
        String source = "if (true) { x = 1;\n";
        Diagnostic error = new Analyzer().analyze(source).diagnostic().orElseThrow();
        assertEquals(List.of(RBRACE), error.expected());
        assertEquals(EOF, error.token().type());
        assertEquals(source.length(), error.token().startOffset());
        assertEquals(source.length(), error.token().endOffset());
        assertEquals(2, error.token().line());
        assertEquals(1, error.token().column());
        assertTrue(error.displayText().contains("конец текста"));
    }

    @Test
    public void reusingAnalyzerDoesNotReusePreviousTokensOrErrors() {
        Analyzer analyzer = new Analyzer();
        assertTrue(analyzer.analyze("if (true) {}").isSuccess());
        assertFalse(analyzer.analyze("").isSuccess());
        AnalysisResult result = analyzer.analyze("if (false) { x = 1; }");
        assertTrue(result.isSuccess());
        assertEquals(1, result.ifCount());
        assertEquals(1, result.assignmentCount());
    }

    @Test
    public void usesLoopsForLongListsAndExpressions() {
        AnalysisResult manyIfs = new Analyzer().analyze("if (true) {} ".repeat(20000));
        assertTrue(manyIfs.isSuccess());
        assertEquals(20000, manyIfs.ifCount());
        AnalysisResult assignments = new Analyzer().analyze("if (true) { " + "x = x - 1; ".repeat(20000) + "}");
        assertTrue(assignments.isSuccess());
        assertEquals(20000, assignments.assignmentCount());
        assertTrue(new Analyzer().analyze("if (true) { x = 1" + " + 1".repeat(20000) + "; }").isSuccess());
        assertTrue(new Analyzer().analyze("if (true" + " && false".repeat(20000) + ") {}").isSuccess());
    }

    @Test
    public void doesNotEvaluateOrOverflowIntegerLiterals() {
        assertTrue(new Analyzer().analyze("if (true) { x = " + "9".repeat(10000) + "; }").isSuccess());
        assertTrue(new Analyzer().analyze("if (unknown > 0) { x = other; }").isSuccess());
    }

    @Test
    public void cancellationIsNotReportedAsAnInputError() {
        try {
            Thread.currentThread().interrupt();
            assertThrows(CancellationException.class, () -> new Analyzer().analyze("if (true) {}"));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    public void tokenAndExpectedListsCannotBeModified() {
        AnalysisResult result = new Analyzer().analyze("if (true) {}");
        assertThrows(UnsupportedOperationException.class, () -> result.tokens().clear());
        Diagnostic error = new Analyzer().analyze("").diagnostic().orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> error.expected().clear());
    }
}
