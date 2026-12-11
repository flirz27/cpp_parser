package parser.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;

public final class Lexer {
    private static final Map<String, TokenType> KEYWORDS = Map.of(
            "if", TokenType.IF, "else", TokenType.ELSE,
            "true", TokenType.TRUE, "false", TokenType.FALSE);

    // C++17 keywords, including alternative spellings of operators.
    private static final Set<String> RESERVED = Set.of((
            "alignas alignof and and_eq asm auto bitand bitor bool break "
            + "case catch char char16_t char32_t class compl const constexpr const_cast "
            + "continue decltype default delete do double dynamic_cast else enum explicit "
            + "export extern false float for friend goto if inline int long mutable "
            + "namespace new noexcept not not_eq nullptr operator or or_eq private protected "
            + "public register reinterpret_cast return short signed sizeof static static_assert "
            + "static_cast struct switch template this thread_local throw true try typedef "
            + "typeid typename union unsigned using virtual void volatile wchar_t while xor xor_eq"
    ).split(" "));

    private static final Map<String, TokenType> SIGNS = Map.ofEntries(
            Map.entry("(", TokenType.LPAREN), Map.entry(")", TokenType.RPAREN),
            Map.entry("{", TokenType.LBRACE), Map.entry("}", TokenType.RBRACE),
            Map.entry(";", TokenType.SEMICOLON), Map.entry("=", TokenType.ASSIGN),
            Map.entry("+", TokenType.PLUS), Map.entry("-", TokenType.MINUS),
            Map.entry("||", TokenType.OR), Map.entry("&&", TokenType.AND),
            Map.entry("==", TokenType.EQ), Map.entry("!=", TokenType.NE),
            Map.entry("<", TokenType.LT), Map.entry("<=", TokenType.LE),
            Map.entry(">", TokenType.GT), Map.entry(">=", TokenType.GE));

    // Check C++ punctuators in longest-first order, including unsupported ones.
    // Otherwise x--1 could incorrectly become x - (-1), for example.
    private static final List<String> PUNCTUATORS = List.of(
            "%:%:", ">>=", "<<=", "->*", "...",
            "++", "--", "+=", "-=", "*=", "/=", "%=", "<<", ">>", "->", ".*", "::",
            "&=", "^=", "|=", "##", "<:", ":>", "<%", "%>", "%:",
            "||", "&&", "==", "!=", "<=", ">=",
            "(", ")", "{", "}", ";", "=", "+", "-", "<", ">",
            "*", "/", "%", "!", "[", "]", "#", "&", "|", "^", "~", "?", ":", ".", ",");

    private final String source;
    private int offset;
    private int line = 1;
    private int column = 1;

    public Lexer(String source) {
        this.source = source;
    }

    public List<Token> tokenize() {
        return scan(false).tokens();
    }

    public ScanResult tokenizeRecovering() {
        return scan(true);
    }

    public record ScanResult(List<Token> tokens, List<Diagnostic> diagnostics) {
        public ScanResult {
            tokens = List.copyOf(tokens);
            diagnostics = List.copyOf(diagnostics);
        }
    }

    private ScanResult scan(boolean recover) {
        List<Token> tokens = new ArrayList<>();
        List<Diagnostic> diagnostics = new ArrayList<>();
        while (offset < source.length()) {
            checkCancelled();
            char ch = source.charAt(offset);
            if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') {
                advance();
                continue;
            }
            try {
                tokens.add(readToken());
            } catch (AnalysisException error) {
                if (!recover) throw error;
                Diagnostic diagnostic = error.diagnostic();
                Token bad = diagnostic.token();
                // Skip an unsupported comment as a whole, not as C++ statements.
                if (bad.lexeme().equals("//")) {
                    while (offset < source.length() && source.charAt(offset) != '\n') advance();
                } else if (bad.lexeme().equals("/*")) {
                    while (offset < source.length() && !source.startsWith("*/", offset)) advance();
                    if (offset < source.length()) { advance(); advance(); }
                }
                bad = token(TokenType.ERROR, bad.startOffset(), bad.line(), bad.column());
                tokens.add(bad);
                diagnostics.add(new Diagnostic(diagnostic.phase(), diagnostic.message(), bad,
                        diagnostic.expected(), "Недопустимая лексема пропущена при разборе."));
            }
        }
        tokens.add(new Token(TokenType.EOF, "", offset, offset, line, column));
        return new ScanResult(tokens, diagnostics);
    }

    private Token readToken() {
        int start = offset;
        int startLine = line;
        int startColumn = column;
        char ch = source.charAt(offset);
        if (isLetter(ch) || ch == '_') {
            do {
                advance();
            } while (offset < source.length() && isIdentifierPart(source.charAt(offset)));
            String word = source.substring(start, offset);
            TokenType type = KEYWORDS.get(word);
            if (type != null) return token(type, start, startLine, startColumn);
            if (RESERVED.contains(word)) {
                throw error("Ключевое слово «" + word + "» не поддерживается.", start, startLine, startColumn);
            }
            return token(TokenType.ID, start, startLine, startColumn);
        }
        if (isDigit(ch)) {
            advance();
            while (offset < source.length()) {
                char next = source.charAt(offset);
                if (isIdentifierPart(next) || next == '.' || next == '\'') {
                    advance();
                } else if ((next == '+' || next == '-') && "eEpP".indexOf(source.charAt(offset - 1)) >= 0) {
                    advance();
                } else break;
            }
            String number = source.substring(start, offset);
            boolean valid = number.length() == 1 || number.charAt(0) != '0';
            for (int i = 0; i < number.length() && valid; i++) valid = isDigit(number.charAt(i));
            if (!valid) {
                throw error("Недопустимая числовая лексема «" + number
                        + "». Ожидалось десятичное целое без суффикса и ведущих нулей.", start, startLine, startColumn);
            }
            return token(TokenType.INTEGER, start, startLine, startColumn);
        }
        if (source.startsWith("//", offset) || source.startsWith("/*", offset)) {
            advance(); advance();
            throw error("Комментарии не поддерживаются выбранной грамматикой.", start, startLine, startColumn);
        }
        for (String sign : PUNCTUATORS) {
            if (source.startsWith(sign, offset)) {
                for (int i = 0; i < sign.length(); i++) advance();
                TokenType type = SIGNS.get(sign);
                if (type == null) {
                    throw error("Знак «" + sign + "» не поддерживается.", start, startLine, startColumn);
                }
                return token(type, start, startLine, startColumn);
            }
        }
        int length = Character.charCount(source.codePointAt(offset));
        for (int i = 0; i < length; i++) advance();
        throw error("Недопустимый символ «" + source.substring(start, offset) + "».", start, startLine, startColumn);
    }

    private Token token(TokenType type, int start, int startLine, int startColumn) {
        return new Token(type, source.substring(start, offset), start, offset, startLine, startColumn);
    }

    private AnalysisException error(String message, int start, int startLine, int startColumn) {
        return new AnalysisException(new Diagnostic(Diagnostic.Phase.LEXICAL, message,
                token(TokenType.ERROR, start, startLine, startColumn), List.of()));
    }

    private void advance() {
        checkCancelled();
        if (source.charAt(offset++) == '\n') {
            line++;
            column = 1;
        } else column++;
    }

    static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
    }

    private static boolean isLetter(char ch) {
        return ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z';
    }

    private static boolean isDigit(char ch) {
        return ch >= '0' && ch <= '9';
    }

    private static boolean isIdentifierPart(char ch) {
        return isLetter(ch) || isDigit(ch) || ch == '_';
    }
}
