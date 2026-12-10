package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

public class PawnMovement implements MovementRule {

    @Override
    public boolean allows(Board board, Move move, PieceColor mover) {
        return isSingleStep(board, move, mover) || isDoubleStep(board, move, mover) || isCapture(board, move, mover);
    }

    private boolean isSingleStep(Board board, Move move, PieceColor mover) {
        return isForward(move, 1, mover) && board.isEmpty(move.to());
    }

    private boolean isDoubleStep(Board board, Move move, PieceColor mover) {
        return isForward(move, 2, mover) && move.from().rank() == mover.pawnStartRank()
                && board.isPathClear(move) && board.isEmpty(move.to());
    }

    private boolean isCapture(Board board, Move move, PieceColor mover) {
        return Math.abs(move.fileDelta()) == 1 && move.rankDelta() == mover.direction()
                && board.isOccupiedBy(move.to(), mover.opposite());
    }

    private boolean isForward(Move move, int squares, PieceColor mover) {
        return move.fileDelta() == 0 && move.rankDelta() == squares * mover.direction();
    }
}
