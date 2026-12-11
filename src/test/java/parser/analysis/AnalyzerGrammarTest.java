package parser.analysis;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.Arrays;
import java.util.Collection;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class AnalyzerGrammarTest {
    @Parameterized.Parameters(name = "{index}: valid={1}, {0}")
    public static Collection<Object[]> examples() {
        return Arrays.asList(new Object[][]{
                {"if (true) {}", true},
                {"if (false) {} else {}", true},
                {"if (x > 0) { y = x; }", true},
                {"if (a == b) { x = 1; } else { x = -1; }", true},
                {"if (count > 0 && a == 3) { count = count - 1; a = 2; }", true},
                {"if (false || x != -2 && y <= 10) { z = y + 1; }", true},
                {"if (x >= 0) { a = 1; } if (false) { b = a - 2 + 3; }", true},
                {"if (-1 < x) { x = x - -2; }", true},
                {"if (true && false || x == 2) { ifx = 0; _a2 = 1; }", true},
                {"if\r\n(true)\t{_value2=123;}", true},
                {"if (1 != -2) { x = - 1 + 2 - 3; }", true},
                {"if (x > 0) { y = z; }", true}, // No declaration/type/value checks.
                {"", false},
                {" \t\r\n", false},
                {"if (x > 0) y = 1;", false},
                {"if (x) { y = 1; }", false},
                {"if (true) { x = 1 }", false},
                {"if (true) {} else if (false) {}", false},
                {"if (true) {} x = 1;", false},
                {"if (true) { if (false) {} }", false},
                {"if (true) {} else x = 1;", false},
                {"if ((x > 0)) {}", false},
                {"if (x + 1 > 0) {}", false},
                {"if (x < b - 2) {}", false},
                {"if (a < b < c) {}", false},
                {"if (true == false) {}", false},
                {"if (x >) {}", false},
                {"if () {}", false},
                {"if (true &&) {}", false},
                {"if (true ||) {}", false},
                {"if (true) {;}", false},
                {"if (true) {};", false},
                {"{ x = 1; }", false},
                {"else { x = 1; }", false},
                {"if (true) {} else {} else {}", false},
                {"if (true) { x = 1;", false},
                {"if (true { x = 1; }", false},
                {"if (true) { x = ; }", false},
                {"if (true) { x = -; }", false},
                {"if (true) { x = -y; }", false},
                {"if (true) { x = true; }", false},
                {"if (true) { x = (1 + 2); }", false},
                {"if (true) { x = y = 1; }", false},
                {"if (true) { x = b * 2; }", false},
                {"if (true) { x = b / 2; }", false},
                {"if (true) { x = b % 2; }", false},
                {"if (!true) {}", false},
                {"if (x = 1) {}", false},
                {"if (true) { x++; }", false},
                {"if (true) { x += 1; }", false},
                {"if (true) { x = y--2; }", false},
                {"if (true) { x = ++2; }", false},
                {"if (true) { x = 01; }", false},
                {"if (true) { x = 0x10; }", false},
                {"if (true) { x = 1.5; }", false},
                {"if (true) { x = 1e-3; }", false},
                {"if (true) { x = 12abc; }", false},
                {"if (true) { int = 1; }", false},
                {"if (true) { x = @; }", false},
                {"if (true) {} //comment", false},
                {"if (true) { /*comment*/ }", false},
                {"if (true and false) {}", false},
                {"if (true) { x = f(); }", false},
                {"if (true) { x = \"abc\"; }", false},
                {"if (true) { имя = 1; }", false},
                {"ifx (true) {}", false}
        });
    }

    private final String source;
    private final boolean valid;

    public AnalyzerGrammarTest(String source, boolean valid) {
        this.source = source;
        this.valid = valid;
    }

    @Test
    public void acceptsExactlyTheSelectedLanguage() {
        AnalysisResult result = new Analyzer().analyze(source);
        assertEquals(result.diagnostic().map(Diagnostic::displayText).orElse(source), valid, result.isSuccess());
        if (valid) assertEquals(TokenType.EOF, result.tokens().get(result.tokens().size() - 1).type());
        else assertTrue(result.diagnostic().isPresent());
    }
}
