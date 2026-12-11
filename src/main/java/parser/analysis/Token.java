package parser.analysis;

/** Offsets use UTF-16, as in Swing; endOffset is exclusive. */
public record Token(TokenType type, String lexeme, int startOffset, int endOffset,
                    int line, int column) {
}
