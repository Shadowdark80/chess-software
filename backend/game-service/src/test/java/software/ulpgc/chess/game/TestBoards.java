package software.ulpgc.chess.game;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Coordinates;
import software.ulpgc.chess.game.architecture.model.Piece;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.PieceType;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public final class TestBoards {
    private static final Map<Character, PieceType> TYPES = Map.of(
            'P', PieceType.PAWN, 'N', PieceType.KNIGHT, 'B', PieceType.BISHOP,
            'R', PieceType.ROOK, 'Q', PieceType.QUEEN, 'K', PieceType.KING);

    private TestBoards() {
    }

    /** Builds a board from entries like "wKe1" (white king on e1) or "bRe8" (black rook on e8). */
    public static Board board(String... entries) {
        return new Board(Arrays.stream(entries).collect(Collectors.toMap(
                entry -> Coordinates.fromString(entry.substring(2)),
                TestBoards::pieceOf)));
    }

    public static Coordinates at(String square) {
        return Coordinates.fromString(square);
    }

    private static Piece pieceOf(String entry) {
        PieceColor color = entry.charAt(0) == 'w' ? PieceColor.WHITE : PieceColor.BLACK;
        return new Piece(TYPES.get(entry.charAt(1)), color);
    }
}
