package parser.analysis;

import java.util.List;
import java.util.stream.Collectors;

public record Diagnostic(Phase phase, String message, Token token, List<TokenType> expected,
                         String recoveryAction) {
    public enum Phase {
        LEXICAL("Лексическая ошибка"), SYNTAX("Синтаксическая ошибка");

        private final String description;

        Phase(String description) {
            this.description = description;
        }
    }

    public Diagnostic {
        expected = List.copyOf(expected);
    }

    public Diagnostic(Phase phase, String message, Token token, List<TokenType> expected) {
        this(phase, message, token, expected, "");
    }

    Diagnostic withRecovery(String action) {
        return new Diagnostic(phase, message, token, expected, action);
    }

    static Diagnostic unexpected(Token actual, TokenType... expected) {
        return new Diagnostic(Phase.SYNTAX, "Неожиданный токен.", actual, List.of(expected));
    }

    public String displayText() {
        String detail = message;
        if (!expected.isEmpty()) {
            String wanted = expected.stream().map(TokenType::description)
                    .collect(Collectors.joining(", "));
            String actual = token.type() == TokenType.EOF ? "конец текста" : "«" + token.lexeme() + "»";
            detail = "Ожидалось: " + wanted + ". Найдено: " + actual + ".";
        }
        return phase.description + " (строка " + token.line() + ", столбец "
                + token.column() + "): " + detail
                + (recoveryAction.isEmpty() ? "" : " " + recoveryAction);
    }
}
