package parser.analysis;

import java.util.List;
import java.util.Optional;

public record AnalysisResult(List<Token> tokens, List<Diagnostic> diagnostics,
                             int ifCount, int assignmentCount) {
    public AnalysisResult {
        tokens = List.copyOf(tokens);
        diagnostics = List.copyOf(diagnostics);
    }

    public boolean isSuccess() {
        return diagnostics.isEmpty();
    }

    /** Kept for callers that only need the first diagnostic. */
    public Optional<Diagnostic> diagnostic() {
        return diagnostics.stream().findFirst();
    }
}
