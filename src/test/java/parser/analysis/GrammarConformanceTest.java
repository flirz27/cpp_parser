package parser.analysis;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

/** An independent production matcher checks the hand-written parser. */
public class GrammarConformanceTest {
    private static final Map<String, List<List<String>>> GRAMMAR = new HashMap<>();
    static {
        rule("Program", "If ProgramTail");
        rule("ProgramTail", "If ProgramTail", "");
        rule("If", "IF LPAREN Condition RPAREN Block ElsePart");
        rule("ElsePart", "ELSE Block", "");
        rule("Block", "LBRACE Assignments RBRACE");
        rule("Assignments", "Assignment Assignments", "");
        rule("Assignment", "ID ASSIGN Expr SEMICOLON");
        rule("Condition", "Conjunction OrTail");
        rule("OrTail", "OR Conjunction OrTail", "");
        rule("Conjunction", "Predicate AndTail");
        rule("AndTail", "AND Predicate AndTail", "");
        rule("Predicate", "Value RelOp Value", "TRUE", "FALSE");
        rule("RelOp", "EQ", "NE", "LT", "LE", "GT", "GE");
        rule("Expr", "Value ExprTail");
        rule("ExprTail", "PLUS Value ExprTail", "MINUS Value ExprTail", "");
        rule("Value", "ID", "Number");
        rule("Number", "INTEGER", "MINUS INTEGER");
    }

    private static void rule(String name, String... alternatives) {
        GRAMMAR.put(name, Arrays.stream(alternatives)
                .map(a -> a.isEmpty() ? List.<String>of() : List.of(a.split(" "))).toList());
    }

    @Test
    public void agreesWithAllProductionsForGeneratedAndMutatedPrograms() {
        Random random = new Random(20261211);
        for (int i = 0; i < 200; i++) {
            StringBuilder program = new StringBuilder();
            for (int j = 0, count = 1 + random.nextInt(3); j < count; j++) {
                program.append("if ( ").append(condition(random)).append(" ) ").append(block(random));
                if (random.nextBoolean()) program.append(" else ").append(block(random));
                program.append(' ');
            }
            assertTrue(new Analyzer().analyze(program.toString()).isSuccess());
            verify(program.toString());

            List<String> lexemes = new ArrayList<>(new Lexer(program.toString()).tokenize().stream()
                    .filter(t -> t.type() != TokenType.EOF).map(Token::lexeme).toList());
            if (random.nextBoolean()) lexemes.remove(random.nextInt(lexemes.size()));
            else lexemes.add(random.nextInt(lexemes.size() + 1),
                    pick(random, "if", "else", "{", ")", ";", "+", "true", "extra"));
            verify(String.join(" ", lexemes));
        }
    }

    private static void verify(String source) {
        List<String> kinds = new Lexer(source).tokenize().stream()
                .filter(t -> t.type() != TokenType.EOF).map(t -> t.type().name()).toList();
        boolean expected = match("Program", 0, kinds, new HashMap<>()).contains(kinds.size());
        assertEquals(source, expected, new Analyzer().analyze(source).isSuccess());
    }

    private record Position(String name, int start) {}

    private static Set<Integer> match(String name, int start, List<String> tokens,
                                      Map<Position, Set<Integer>> memo) {
        Position key = new Position(name, start);
        if (memo.containsKey(key)) return memo.get(key);
        Set<Integer> result = new HashSet<>();
        for (List<String> alternative : GRAMMAR.get(name)) {
            Set<Integer> positions = Set.of(start);
            for (String symbol : alternative) {
                Set<Integer> next = new HashSet<>();
                for (int position : positions) {
                    if (GRAMMAR.containsKey(symbol)) next.addAll(match(symbol, position, tokens, memo));
                    else if (position < tokens.size() && symbol.equals(tokens.get(position))) next.add(position + 1);
                }
                positions = next;
            }
            result.addAll(positions);
        }
        memo.put(key, result);
        return result;
    }

    private static String value(Random random) {
        return pick(random, "x", "a", "0", "2", "- 1");
    }

    private static String predicate(Random random) {
        if (random.nextBoolean()) return pick(random, "true", "false");
        return value(random) + " " + pick(random, "==", "!=", "<", "<=", ">", ">=") + " " + value(random);
    }

    private static String condition(Random random) {
        StringBuilder text = new StringBuilder(predicate(random));
        for (int i = 0, n = random.nextInt(3); i < n; i++) {
            text.append(' ').append(pick(random, "&&", "||")).append(' ').append(predicate(random));
        }
        return text.toString();
    }

    private static String block(Random random) {
        StringBuilder text = new StringBuilder("{ ");
        for (int i = 0, n = random.nextInt(3); i < n; i++) {
            text.append("x = ").append(value(random));
            for (int j = 0, ops = random.nextInt(3); j < ops; j++) {
                text.append(' ').append(pick(random, "+", "-")).append(' ').append(value(random));
            }
            text.append(" ; ");
        }
        return text.append(" }").toString();
    }

    private static String pick(Random random, String... values) {
        return values[random.nextInt(values.length)];
    }
}
