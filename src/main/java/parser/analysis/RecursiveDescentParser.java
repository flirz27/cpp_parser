package parser.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import static parser.analysis.TokenType.*;
import static parser.analysis.RecoveryGrammar.*;
import static parser.analysis.RecoveryGrammar.Nonterminal.*;

/** Predictive parser for productions (01)-(17), with iterative tails and lists. */
final class RecursiveDescentParser {
    private final List<Token> tokens;
    private final List<Pending> residual = new ArrayList<>();
    private final Deque<Token> virtual = new ArrayDeque<>();
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private int index;
    private int ifCount;
    private int assignmentCount;

    RecursiveDescentParser(List<Token> tokens) {
        this.tokens = tokens;
        residual.add(new Pending(Program, Program));
        residual.add(new Pending(symbol(EOF), Program));
    }

    void parseProgram() {
        expand(Program, If, ProgramTail);
        parseIf();
        while (true) {
            require(IF, EOF);
            if (current().type() == EOF) { expand(ProgramTail); break; }
            expand(ProgramTail, If, ProgramTail);
            parseIf();
        }
        expect(EOF);
    }

    private void parseIf() {
        expand(If, IF, LPAREN, Condition, RPAREN, Block, ElsePart);
        expect(IF);
        expect(LPAREN);
        parseCondition();
        expect(RPAREN);
        parseBlock();
        require(ELSE, IF, EOF);
        if (current().type() == ELSE) {
            expand(ElsePart, ELSE, Block);
            expect(ELSE);
            parseBlock();
        } else expand(ElsePart);
        require(IF, EOF);
        ifCount++;
    }

    private void parseBlock() {
        expand(Block, LBRACE, Assignments, RBRACE);
        expect(LBRACE);
        while (true) {
            if (current().type() == EOF) { expand(Assignments); break; }
            require(ID, RBRACE);
            if (current().type() == RBRACE) { expand(Assignments); break; }
            expand(Assignments, Assignment, Assignments);
            parseAssignment();
        }
        expect(RBRACE);
    }

    private void parseAssignment() {
        expand(Assignment, ID, ASSIGN, Expr, SEMICOLON);
        expect(ID);
        expect(ASSIGN);
        parseExpr();
        expect(SEMICOLON);
        assignmentCount++;
    }

    private void parseCondition() {
        expand(Condition, Conjunction, OrTail);
        parseConjunction();
        while (true) {
            require(OR, RPAREN);
            if (current().type() == RPAREN) { expand(OrTail); break; }
            expand(OrTail, OR, Conjunction, OrTail);
            expect(OR);
            parseConjunction();
        }
    }

    private void parseConjunction() {
        expand(Conjunction, Predicate, AndTail);
        parsePredicate();
        while (true) {
            require(AND, OR, RPAREN);
            if (current().type() != AND) { expand(AndTail); break; }
            expand(AndTail, AND, Predicate, AndTail);
            expect(AND);
            parsePredicate();
        }
    }

    private void parsePredicate() {
        require(ID, INTEGER, MINUS, TRUE, FALSE);
        if (current().type() == TRUE || current().type() == FALSE) {
            TokenType kind = current().type();
            expand(Predicate, kind);
            expect(kind);
            return;
        }
        expand(Predicate, Value, RelOp, Value);
        parseValue();
        parseRelOp();
        parseValue();
    }

    private void parseRelOp() {
        require(EQ, NE, LT, LE, GT, GE);
        TokenType kind = current().type();
        expand(RelOp, kind);
        expect(kind);
    }

    private void parseExpr() {
        expand(Expr, Value, ExprTail);
        parseValue();
        while (true) {
            require(PLUS, MINUS, SEMICOLON);
            if (current().type() == SEMICOLON) { expand(ExprTail); break; }
            TokenType kind = current().type();
            expand(ExprTail, kind, Value, ExprTail);
            expect(kind);
            parseValue();
        }
    }

    private void parseValue() {
        require(ID, INTEGER, MINUS);
        if (current().type() == ID) {
            expand(Value, ID);
            expect(ID);
        } else {
            expand(Value, Number);
            parseNumber();
        }
    }

    private void parseNumber() {
        require(INTEGER, MINUS);
        if (current().type() == MINUS) {
            expand(Number, MINUS, INTEGER);
            expect(MINUS);
        } else expand(Number, INTEGER);
        expect(INTEGER);
    }

    private Token current() {
        Lexer.checkCancelled();
        if (!virtual.isEmpty()) return virtual.peekFirst();
        // The scanner already reported these lexemes; do not duplicate them as
        // unexpected-token diagnostics. The original token list is retained.
        while (tokens.get(index).type() == ERROR) {
            Lexer.checkCancelled();
            index++;
        }
        return tokens.get(index);
    }

    private void advance() {
        Token token = current();
        if (residual.isEmpty() || !residual.get(0).symbol().equals(symbol(token.type()))) {
            throw new IllegalStateException("Terminal does not match residual grammar: " + token);
        }
        residual.remove(0);
        if (!virtual.isEmpty()) virtual.removeFirst();
        else if (token.type() != EOF) index++;
    }

    private void expect(TokenType kind) {
        require(kind);
        advance();
    }

    private void require(TokenType... expected) {
        while (true) {
            Token actual = current();
            for (TokenType kind : expected) if (actual.type() == kind) return;
            if (!virtual.isEmpty()) throw new IllegalStateException("Invalid recovery completion: " + actual);
            IronsRecovery.Repair repair = IronsRecovery.restore(residual, tokens, index);
            diagnostics.add(Diagnostic.unexpected(actual, expected).withRecovery(repair.description()));
            index = repair.nextIndex();
            virtual.addAll(repair.inserted());
        }
    }

    /** Replace the active nonterminal with its selected production's RHS. */
    private void expand(Nonterminal nonterminal, Object... right) {
        if (residual.isEmpty() || residual.get(0).symbol() != nonterminal) {
            throw new IllegalStateException("Nonterminal does not match residual grammar: " + nonterminal);
        }
        residual.remove(0);
        for (int i = right.length - 1; i >= 0; i--) {
            residual.add(0, new Pending(symbol(right[i]), nonterminal));
        }
    }

    List<Diagnostic> diagnostics() { return List.copyOf(diagnostics); }
    int ifCount() { return ifCount; }
    int assignmentCount() { return assignmentCount; }
}
