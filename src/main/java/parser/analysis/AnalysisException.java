package parser.analysis;

/** Internal control flow for stopping at the first input error. */
final class AnalysisException extends RuntimeException {
    private final Diagnostic diagnostic;

    AnalysisException(Diagnostic diagnostic) {
        super(diagnostic.displayText());
        this.diagnostic = diagnostic;
    }

    Diagnostic diagnostic() {
        return diagnostic;
    }
}
