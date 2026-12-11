package parser.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;

/** Stateless entry point shared by the GUI and tests. No input is executed. */
public final class Analyzer {
    public AnalysisResult analyze(String source) {
        Objects.requireNonNull(source, "source");
        Lexer.ScanResult scanned = new Lexer(source).tokenizeRecovering();
        RecursiveDescentParser parser = new RecursiveDescentParser(scanned.tokens());
        parser.parseProgram();
        ArrayList<Diagnostic> diagnostics = new ArrayList<>(scanned.diagnostics());
        diagnostics.addAll(parser.diagnostics());
        diagnostics.sort(Comparator.comparingInt(d -> d.token().startOffset()));
        return new AnalysisResult(scanned.tokens(), diagnostics, parser.ifCount(), parser.assignmentCount());
    }
}
