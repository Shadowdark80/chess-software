package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.game.TestBoards.board;

class PawnMovementTest {
    private final PawnMovement pawn = new PawnMovement();

    private boolean white(Board board, String from, String to) {
        return pawn.allows(board, Move.fromTo(from, to), PieceColor.WHITE);
    }

    private boolean black(Board board, String from, String to) {
        return pawn.allows(board, Move.fromTo(from, to), PieceColor.BLACK);
    }

    @Test
    void steps_one_square_forward_to_an_empty_square() {
        assertTrue(white(board("wPe3"), "e3", "e4"));
        assertFalse(white(board("wPe3", "bPe4"), "e3", "e4"));
        assertTrue(black(board("bPe6"), "e6", "e5"));
    }

    @Test
    void steps_two_squares_only_from_the_start_rank_with_a_clear_path() {
        assertTrue(white(board("wPe2"), "e2", "e4"));
        assertTrue(black(board("bPd7"), "d7", "d5"));
        assertFalse(white(board("wPe3"), "e3", "e5"));
        assertFalse(white(board("wPe2", "bNe3"), "e2", "e4"));
        assertFalse(white(board("wPe2", "bNe4"), "e2", "e4"));
    }

    @Test
    void captures_diagonally_forward_only_enemy_pieces() {
        assertTrue(white(board("wPe4", "bPd5"), "e4", "d5"));
        assertTrue(black(board("bPd5", "wPe4"), "d5", "e4"));
        assertFalse(white(board("wPe4"), "e4", "d5"));
        assertFalse(white(board("wPe4", "wPd5"), "e4", "d5"));
        assertFalse(white(board("wPe4", "bPd3"), "e4", "d3"));
    }

    @Test
    void never_moves_backwards_or_sideways() {
        assertFalse(white(board("wPe4"), "e4", "e3"));
        assertFalse(black(board("bPe5"), "e5", "e6"));
        assertFalse(white(board("wPe4"), "e4", "f4"));
    }
}
