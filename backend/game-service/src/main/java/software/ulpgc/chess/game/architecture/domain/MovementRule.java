package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

@FunctionalInterface
public interface MovementRule {
    boolean allows(Board board, Move move, PieceColor mover);
}
