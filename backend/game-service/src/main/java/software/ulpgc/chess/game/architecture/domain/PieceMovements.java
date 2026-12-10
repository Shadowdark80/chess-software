package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.PieceType;

import java.util.Map;

public class PieceMovements implements MovementRule {
    private static final MovementRule ROOK = (board, move, mover) -> move.isStraight() && board.isPathClear(move);
    private static final MovementRule BISHOP = (board, move, mover) -> move.isDiagonal() && board.isPathClear(move);

    private final Map<PieceType, MovementRule> rules = Map.of(
            PieceType.PAWN, new PawnMovement(),
            PieceType.KNIGHT, (board, move, mover) -> move.isKnightJump(),
            PieceType.BISHOP, BISHOP,
            PieceType.ROOK, ROOK,
            PieceType.QUEEN, (board, move, mover) -> ROOK.allows(board, move, mover) || BISHOP.allows(board, move, mover),
            PieceType.KING, (board, move, mover) -> move.isKingStep());

    @Override
    public boolean allows(Board board, Move move, PieceColor mover) {
        return board.pieceAt(move.from())
                .map(piece -> rules.get(piece.type()).allows(board, move, piece.color()))
                .orElse(false);
    }
}
