package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PiecePlayerResultTest {

    @Test
    void pawn_is_promoted_to_queen_on_last_rank() {
        assertEquals(new Piece(PieceType.QUEEN, PieceColor.WHITE),
                new Piece(PieceType.PAWN, PieceColor.WHITE).arrivingAt(Coordinates.fromString("a8")));
        assertEquals(new Piece(PieceType.QUEEN, PieceColor.BLACK),
                new Piece(PieceType.PAWN, PieceColor.BLACK).arrivingAt(Coordinates.fromString("h1")));
    }

    @Test
    void other_arrivals_keep_the_piece() {
        Piece pawn = new Piece(PieceType.PAWN, PieceColor.WHITE);
        Piece rook = new Piece(PieceType.ROOK, PieceColor.WHITE);
        assertSame(pawn, pawn.arrivingAt(Coordinates.fromString("a7")));
        assertSame(rook, rook.arrivingAt(Coordinates.fromString("a8")));
    }

    @Test
    void piece_requires_type_and_color() {
        assertThrows(NullPointerException.class, () -> new Piece(null, PieceColor.WHITE));
        assertThrows(NullPointerException.class, () -> new Piece(PieceType.KING, null));
        assertTrue(new Piece(PieceType.KING, PieceColor.BLACK).is(PieceType.KING, PieceColor.BLACK));
        assertFalse(new Piece(PieceType.KING, PieceColor.BLACK).is(PieceType.KING, PieceColor.WHITE));
    }

    @Test
    void player_requires_id_and_name() {
        assertThrows(NullPointerException.class, () -> new Player(null, "Ana"));
        assertThrows(NullPointerException.class, () -> new Player("u1", null));
        assertThrows(IllegalArgumentException.class, () -> new Player(" ", "Ana"));
        assertThrows(IllegalArgumentException.class, () -> new Player("u1", ""));
    }

    @Test
    void results_name_the_winner_and_reason() {
        assertEquals(new GameResult(GameResult.Outcome.WHITE_WINS, GameResult.EndReason.CHECKMATE), GameResult.checkmate(PieceColor.WHITE));
        assertEquals(new GameResult(GameResult.Outcome.BLACK_WINS, GameResult.EndReason.RESIGNATION), GameResult.resignation(PieceColor.BLACK));
        assertEquals(new GameResult(GameResult.Outcome.DRAW, GameResult.EndReason.STALEMATE), GameResult.stalemate());
        assertThrows(NullPointerException.class, () -> new GameResult(null, GameResult.EndReason.CHECKMATE));
        assertThrows(NullPointerException.class, () -> new GameResult(GameResult.Outcome.DRAW, null));
    }
}
