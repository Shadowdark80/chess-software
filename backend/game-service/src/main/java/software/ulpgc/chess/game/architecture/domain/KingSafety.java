package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Coordinates;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

public class KingSafety {
    private final MovementRule movements;

    public KingSafety(MovementRule movements) {
        this.movements = movements;
    }

    public boolean isInCheck(Board board, PieceColor color) {
        return board.kingOf(color)
                .map(king -> isAttacked(board, king, color.opposite()))
                .orElse(false);
    }

    private boolean isAttacked(Board board, Coordinates square, PieceColor attacker) {
        return board.squaresOf(attacker).stream()
                .anyMatch(from -> movements.allows(board, new Move(from, square), attacker));
    }
}
