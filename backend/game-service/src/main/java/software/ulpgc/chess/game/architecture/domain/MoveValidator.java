package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import java.util.List;
import java.util.Optional;

public class MoveValidator {
    private record Check(String message, MovementRule rule) {}

    private final List<Check> checks;

    public MoveValidator(MovementRule movements, KingSafety kingSafety) {
        this.checks = List.of(
                new Check("There is no piece of yours on the origin square.", (board, move, mover) -> board.isOccupiedBy(move.from(), mover)),
                new Check("You cannot capture your own piece.", (board, move, mover) -> !board.isOccupiedBy(move.to(), mover)),
                new Check("That piece cannot move that way.", movements),
                new Check("That move leaves your king in check.", (board, move, mover) -> !kingSafety.isInCheck(board.apply(move), mover)));
    }

    public void validate(Board board, Move move, PieceColor mover) {
        violation(board, move, mover).ifPresent(message -> {
            throw new IllegalArgumentException("Invalid move " + move + ": " + message);
        });
    }

    public boolean isLegal(Board board, Move move, PieceColor mover) {
        return violation(board, move, mover).isEmpty();
    }

    private Optional<String> violation(Board board, Move move, PieceColor mover) {
        return checks.stream()
                .filter(check -> !check.rule().allows(board, move, mover))
                .map(Check::message)
                .findFirst();
    }
}
