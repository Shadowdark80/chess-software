package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Coordinates;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import java.util.Optional;

public class GameReferee {
    private final MoveValidator validator;
    private final KingSafety kingSafety;

    public GameReferee(MoveValidator validator, KingSafety kingSafety) {
        this.validator = validator;
        this.kingSafety = kingSafety;
    }

    public Optional<GameResult> verdict(Board board, PieceColor toMove) {
        return Optional.of(toMove)
                .filter(color -> !hasLegalMove(board, color))
                .map(color -> endingFor(board, color));
    }

    private GameResult endingFor(Board board, PieceColor stuck) {
        return kingSafety.isInCheck(board, stuck) ? GameResult.checkmate(stuck.opposite()) : GameResult.stalemate();
    }

    private boolean hasLegalMove(Board board, PieceColor color) {
        return board.squaresOf(color).stream()
                .flatMap(from -> Coordinates.all().stream().filter(to -> !to.equals(from)).map(to -> new Move(from, to)))
                .anyMatch(move -> validator.isLegal(board, move, color));
    }
}
