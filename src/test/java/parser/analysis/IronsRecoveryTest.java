package parser.analysis;

import org.junit.Test;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;
import static parser.analysis.TokenType.*;

public class IronsRecoveryTest {
    @Test
    public void continuesThroughSeveralAssignmentsAndFollowingIf() {
        String text = "if (true) { a = 1 b = 2; c = 3 } if (false) { d = 4 e = 5; }";
        AnalysisResult result = new Analyzer().analyze(text);
        assertFalse(result.isSuccess());
        assertEquals(3, result.diagnostics().size());
        assertEquals(2, result.ifCount());
        assertEquals(5, result.assignmentCount());
        assertEquals(List.of("b", "}", "e"), result.diagnostics().stream().map(d -> d.token().lexeme()).toList());
        assertTrue(result.diagnostics().stream().allMatch(d -> d.recoveryAction().contains("виртуально вставлено: ;")));
    }

    @Test
    public void completesMissingOperandsAtDifferentDepths() {
        AnalysisResult result = new Analyzer().analyze(
                "if (x > && true) { x = 1; } if (false) { y = ; z = 2; }");
        assertFalse(result.isSuccess());
        assertEquals(2, result.diagnostics().size());
        assertEquals(AND, result.diagnostics().get(0).token().type());
        assertEquals(SEMICOLON, result.diagnostics().get(1).token().type());
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("_error"));
        assertEquals(2, result.ifCount());
        assertEquals(3, result.assignmentCount());
    }

    @Test
    public void usesFirstOfRelOpAsARecoveryPoint() {
        AnalysisResult result = new Analyzer().analyze("if (x + < 1) {} if (false) { x = 1 }");
        assertEquals(2, result.diagnostics().size());
        Diagnostic first = result.diagnostics().get(0);
        assertEquals(PLUS, first.token().type());
        assertTrue(first.recoveryAction().contains("пропущено токенов: 1"));
        assertTrue(first.recoveryAction().contains("<RelOp>"));
        assertEquals(2, result.ifCount());
    }

    @Test
    public void skipsBadFragmentAndResumesTheNearestAssignments() {
        AnalysisResult result = new Analyzer().analyze(
                "if (true) { x = 1; ( ) ; y = 2; } if (false) { z = ; }");
        assertFalse(result.isSuccess());
        assertEquals(2, result.diagnostics().size());
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("пропущено токенов: 3"));
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("<Assignments>"));
        assertEquals(3, result.assignmentCount());
        assertEquals(2, result.ifCount());
    }

    @Test
    public void completesSeveralUnfinishedSubtreesBeforeElse() {
        AnalysisResult result = new Analyzer().analyze("if (x > 0) { a = 1 else { b = 2; }");
        assertFalse(result.isSuccess());
        assertEquals(1, result.diagnostics().size());
        assertEquals(ELSE, result.diagnostics().get(0).token().type());
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("виртуально вставлено: ; }"));
        assertEquals(1, result.ifCount());
        assertEquals(2, result.assignmentCount());
    }

    @Test
    public void choosesNearestValueRatherThanAnOuterStatement() {
        AnalysisResult result = new Analyzer().analyze("if (x y) { a = 1; } if (false) { b = 2 }");
        assertEquals(2, result.diagnostics().size());
        assertEquals("y", result.diagnostics().get(0).token().lexeme());
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("виртуально вставлено: =="));
        assertEquals(2, result.ifCount());
        assertEquals(2, result.assignmentCount());
    }

    @Test
    public void keepsElseAvailableForItsIf() {
        AnalysisResult result = new Analyzer().analyze(
                "if (true) { x = 1; else { y = 2; } if (false) { z = 3 }");
        assertEquals(2, result.diagnostics().size());
        assertEquals(ELSE, result.diagnostics().get(0).token().type());
        assertTrue(result.diagnostics().get(0).recoveryAction().contains("виртуально вставлено: }"));
        assertEquals(3, result.assignmentCount());
        assertEquals(2, result.ifCount());
    }

    @Test
    public void reportsLexicalAndSyntaxErrorsAndKeepsOriginalTokens() {
        String source = "if (true) { x = @; y = 12abc; z = 3 } if (false) { a = ; }";
        AnalysisResult result = new Analyzer().analyze(source);
        assertFalse(result.isSuccess());
        List<Diagnostic> lexical = result.diagnostics().stream()
                .filter(d -> d.phase() == Diagnostic.Phase.LEXICAL).toList();
        assertEquals(List.of("@", "12abc"), lexical.stream().map(d -> d.token().lexeme()).toList());
        assertTrue(result.diagnostics().stream().filter(d -> d.phase() == Diagnostic.Phase.SYNTAX).count() >= 3);
        int previous = -1;
        for (Diagnostic error : result.diagnostics()) {
            assertTrue(error.token().startOffset() >= previous);
            previous = error.token().startOffset();
        }
        for (Token token : result.tokens()) {
            assertEquals(token.lexeme(), source.substring(token.startOffset(), token.endOffset()));
        }
        assertTrue(result.tokens().stream().noneMatch(t -> t.lexeme().equals("_error")));
        assertEquals(2, result.ifCount());
    }

    @Test
    public void unsupportedCommentIsSkippedAsOneLexeme() {
        String source = "if (true) {} /* if (broken { */ if (false) { x = 1 }";
        AnalysisResult result = new Analyzer().analyze(source);
        assertFalse(result.isSuccess());
        assertEquals(2, result.diagnostics().size());
        assertEquals("/* if (broken { */", result.diagnostics().get(0).token().lexeme());
        assertEquals(Diagnostic.Phase.LEXICAL, result.diagnostics().get(0).phase());
        assertEquals(Diagnostic.Phase.SYNTAX, result.diagnostics().get(1).phase());
        assertEquals(2, result.ifCount());
    }

    @Test
    public void finishesIncompleteInputAtEofWithoutClaimingSuccess() {
        for (String source : List.of("", "if", "if (", "if (x >", "if (true) { x =", "if (true) {} else")) {
            AnalysisResult result = new Analyzer().analyze(source);
            assertFalse(source, result.isSuccess());
            assertEquals(source, 1, result.diagnostics().size());
            assertEquals(EOF, result.diagnostic().orElseThrow().token().type());
            assertEquals(source.length(), result.diagnostic().orElseThrow().token().startOffset());
            assertFalse(result.diagnostic().orElseThrow().recoveryAction().isEmpty());
        }
    }

    @Test
    public void preservesOriginalCrLfPositionsAfterVirtualInsertions() {
        String source = "if (true) {\r\n\ta = 1\r\n\tb = 2\r\n}";
        AnalysisResult result = new Analyzer().analyze(source);
        assertEquals(2, result.diagnostics().size());
        assertEquals(source.indexOf("b ="), result.diagnostics().get(0).token().startOffset());
        assertEquals(3, result.diagnostics().get(0).token().line());
        assertEquals(2, result.diagnostics().get(0).token().column());
        assertEquals(4, result.diagnostics().get(1).token().line());
        assertEquals(1, result.diagnostics().get(1).token().column());
    }

    @Test
    public void recoveryStateAndDiagnosticsDoNotLeakBetweenRuns() {
        Analyzer analyzer = new Analyzer();
        AnalysisResult invalid = analyzer.analyze("if (true) { x = 1 }");
        assertFalse(invalid.isSuccess());
        assertThrows(UnsupportedOperationException.class, () -> invalid.diagnostics().clear());
        assertEquals(invalid.diagnostics().get(0), invalid.diagnostic().orElseThrow());
        assertTrue(analyzer.analyze("if (false) {}").diagnostics().isEmpty());
    }

    @Test(timeout = 10000)
    public void manyRecoveriesDoNotLoopOrGrowTheCallStack() {
        AnalysisResult result = new Analyzer().analyze("if (true) { " + "x = 1 ".repeat(10000) + "}");
        assertFalse(result.isSuccess());
        assertEquals(10000, result.diagnostics().size());
        assertEquals(10000, result.assignmentCount());
    }

    @Test(timeout = 10000)
    public void arbitraryMalformedInputAlwaysTerminates() {
        Random random = new Random(20261212);
        String[] parts = {"if", "else", "true", "false", "x", "0", "-", ";", "(", ")", "{", "}",
                "==", "+", "&&", "||", ">", "@", "++", "1.5"};
        for (int i = 0; i < 2500; i++) {
            StringBuilder source = new StringBuilder();
            for (int j = 0, size = random.nextInt(40); j < size; j++) {
                source.append(parts[random.nextInt(parts.length)]).append(' ');
            }
            AnalysisResult result = new Analyzer().analyze(source.toString());
            assertEquals(EOF, result.tokens().get(result.tokens().size() - 1).type());
            assertEquals(result.diagnostics().isEmpty(), result.isSuccess());
        }
    }
}
