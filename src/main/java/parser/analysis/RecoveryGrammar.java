package parser.analysis;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static parser.analysis.TokenType.*;
import static parser.analysis.RecoveryGrammar.Nonterminal.*;

/** FIRST and shortest terminal derivations for exactly productions (01)-(17). */
final class RecoveryGrammar {
    sealed interface Symbol permits Terminal, Nonterminal {}
    record Terminal(TokenType type) implements Symbol {}
    enum Nonterminal implements Symbol {
        Program, ProgramTail, If, ElsePart, Block, Assignments, Assignment,
        Condition, OrTail, Conjunction, AndTail, Predicate, RelOp, Expr, ExprTail, Value, Number
    }
    record Pending(Symbol symbol, Nonterminal owner) {}

    private static final Map<Nonterminal, List<List<Symbol>>> RULES = new EnumMap<>(Nonterminal.class);
    private static final Map<Nonterminal, Set<TokenType>> FIRST = new EnumMap<>(Nonterminal.class);
    private static final Map<Nonterminal, List<TokenType>> SHORTEST = new EnumMap<>(Nonterminal.class);
    private static final Set<Nonterminal> NULLABLE = EnumSet.noneOf(Nonterminal.class);

    static {
        rule(Program, new Object[]{If, ProgramTail});
        rule(ProgramTail, new Object[]{If, ProgramTail}, new Object[]{});
        rule(If, new Object[]{IF, LPAREN, Condition, RPAREN, Block, ElsePart});
        rule(ElsePart, new Object[]{ELSE, Block}, new Object[]{});
        rule(Block, new Object[]{LBRACE, Assignments, RBRACE});
        rule(Assignments, new Object[]{Assignment, Assignments}, new Object[]{});
        rule(Assignment, new Object[]{ID, ASSIGN, Expr, SEMICOLON});
        rule(Condition, new Object[]{Conjunction, OrTail});
        rule(OrTail, new Object[]{OR, Conjunction, OrTail}, new Object[]{});
        rule(Conjunction, new Object[]{Predicate, AndTail});
        rule(AndTail, new Object[]{AND, Predicate, AndTail}, new Object[]{});
        rule(Predicate, new Object[]{Value, RelOp, Value}, new Object[]{TRUE}, new Object[]{FALSE});
        rule(RelOp, new Object[]{EQ}, new Object[]{NE}, new Object[]{LT}, new Object[]{LE}, new Object[]{GT}, new Object[]{GE});
        rule(Expr, new Object[]{Value, ExprTail});
        rule(ExprTail, new Object[]{PLUS, Value, ExprTail}, new Object[]{MINUS, Value, ExprTail}, new Object[]{});
        rule(Value, new Object[]{ID}, new Object[]{Number});
        rule(Number, new Object[]{INTEGER}, new Object[]{MINUS, INTEGER});
        for (Nonterminal n : Nonterminal.values()) FIRST.put(n, EnumSet.noneOf(TokenType.class));
        boolean changed;
        do {
            changed = false;
            for (Nonterminal n : Nonterminal.values()) {
                for (List<Symbol> rhs : RULES.get(n)) {
                    boolean nullable = true;
                    for (Symbol symbol : rhs) {
                        changed |= FIRST.get(n).addAll(first(symbol));
                        if (!(symbol instanceof Nonterminal child && NULLABLE.contains(child))) {
                            nullable = false;
                            break;
                        }
                    }
                    if (nullable) changed |= NULLABLE.add(n);
                    List<TokenType> word = new ArrayList<>();
                    boolean known = true;
                    for (Symbol symbol : rhs) {
                        List<TokenType> part = shortest(symbol);
                        if (part == null) { known = false; break; }
                        word.addAll(part);
                    }
                    if (known && (!SHORTEST.containsKey(n) || word.size() < SHORTEST.get(n).size())) {
                        SHORTEST.put(n, List.copyOf(word));
                        changed = true;
                    }
                }
            }
        } while (changed);
        if (SHORTEST.size() != Nonterminal.values().length) throw new ExceptionInInitializerError("Incomplete recovery grammar");
    }

    private static void rule(Nonterminal name, Object[]... alternatives) {
        List<List<Symbol>> productions = new ArrayList<>();
        for (Object[] alternative : alternatives) {
            List<Symbol> symbols = new ArrayList<>();
            for (Object value : alternative) symbols.add(symbol(value));
            productions.add(List.copyOf(symbols));
        }
        RULES.put(name, List.copyOf(productions));
    }

    static Symbol symbol(Object value) {
        return value instanceof TokenType kind ? new Terminal(kind) : (Symbol) value;
    }

    static Set<TokenType> first(Symbol symbol) {
        return symbol instanceof Terminal terminal ? Set.of(terminal.type()) : FIRST.get((Nonterminal) symbol);
    }

    static List<TokenType> shortest(Symbol symbol) {
        return symbol instanceof Terminal terminal ? List.of(terminal.type()) : SHORTEST.get((Nonterminal) symbol);
    }

    static String label(Pending pending) {
        String symbol = pending.symbol() instanceof Terminal t ? t.type().description() : "<" + pending.symbol() + ">";
        return symbol + " (продолжение <" + pending.owner() + ">)";
    }

    static String lexeme(TokenType kind) {
        return switch (kind) {
            case ID -> "_error";
            case INTEGER -> "0";
            case IF -> "if"; case ELSE -> "else"; case TRUE -> "true"; case FALSE -> "false";
            case LPAREN -> "("; case RPAREN -> ")"; case LBRACE -> "{"; case RBRACE -> "}";
            case SEMICOLON -> ";"; case ASSIGN -> "="; case OR -> "||"; case AND -> "&&";
            case EQ -> "=="; case NE -> "!="; case LT -> "<"; case LE -> "<="; case GT -> ">"; case GE -> ">=";
            case PLUS -> "+"; case MINUS -> "-";
            case EOF, ERROR -> "";
        };
    }
}
