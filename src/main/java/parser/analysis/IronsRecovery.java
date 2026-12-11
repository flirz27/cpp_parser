package parser.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static parser.analysis.RecoveryGrammar.*;

/**
 * Irons recovery for the live residual sentential form L of recursive descent.
 * Discard input until its next token belongs to FIRST(U), U in L, choose the
 * nearest unfinished subtree, then generate q to complete the preceding pieces.
 * q is fed back as virtual tokens; source offsets and the original input stay intact.
 */
final class IronsRecovery {
    record Repair(int nextIndex, List<Token> inserted, String description) {}

    static Repair restore(List<Pending> residual, List<Token> input, int start) {
        int index = start;
        while (true) {
            Lexer.checkCancelled();
            Token actual = input.get(index);
            for (int target = 0; target < residual.size(); target++) {
                if (!first(residual.get(target).symbol()).contains(actual.type())) continue;
                List<Token> q = new ArrayList<>();
                for (int i = 0; i < target; i++) {
                    for (TokenType kind : shortest(residual.get(i).symbol())) {
                        q.add(new Token(kind, lexeme(kind), actual.startOffset(), actual.startOffset(),
                                actual.line(), actual.column()));
                    }
                }
                if (index == start && q.isEmpty()) {
                    throw new IllegalStateException("Recovery made no progress for " + residual.get(target));
                }
                StringBuilder action = new StringBuilder("Восстановление по Айронсу: ");
                if (index > start) {
                    Token first = input.get(start);
                    Token last = input.get(index - 1);
                    action.append("пропущено токенов: ").append(index - start)
                            .append(" (позиции ").append(first.startOffset()).append("..").append(last.endOffset()).append("); ");
                }
                if (!q.isEmpty()) {
                    action.append("виртуально вставлено: ")
                            .append(q.stream().map(Token::lexeme).collect(Collectors.joining(" "))).append("; ");
                }
                action.append("продолжение с ").append(label(residual.get(target))).append('.');
                return new Repair(index, List.copyOf(q), action.toString());
            }
            // EOF is always present in the residual form. Never skip past it.
            if (actual.type() == TokenType.EOF) throw new IllegalStateException("No EOF continuation in recovery stack");
            index++;
        }
    }
}
