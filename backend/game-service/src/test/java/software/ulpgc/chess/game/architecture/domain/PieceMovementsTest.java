package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.BoardFactory;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.game.TestBoards.board;

class PieceMovementsTest {
    private final PieceMovements movements = new PieceMovements();

    private boolean allows(Board board, String from, String to) {
        return movements.allows(board, Move.fromTo(from, to), PieceColor.WHITE);
    }

    @Test
    void rook_moves_in_straight_lines_until_blocked() {
        Board board = board("wRd4", "wPd6");
        assertTrue(allows(board, "d4", "a4"));
        assertTrue(allows(board, "d4", "d5"));
        assertFalse(allows(board, "d4", "d8"));
        assertFalse(allows(board, "d4", "e5"));
    }

    @Test
    void bishop_moves_diagonally_until_blocked() {
        Board board = board("wBc1", "bPe3");
        assertTrue(allows(board, "c1", "a3"));
        assertTrue(allows(board, "c1", "e3"));
        assertFalse(allows(board, "c1", "f4"));
        assertFalse(allows(board, "c1", "c4"));
    }

    @Test
    void queen_combines_rook_and_bishop() {
        Board board = board("wQd1");
        assertTrue(allows(board, "d1", "d8"));
        assertTrue(allows(board, "d1", "h5"));
        assertFalse(allows(board, "d1", "e3"));
        assertFalse(allows(BoardFactory.createStandardBoard(), "d1", "d3"));
    }

    @Test
    void knight_jumps_over_pieces() {
        Board standard = BoardFactory.createStandardBoard();
        assertTrue(allows(standard, "g1", "f3"));
        assertTrue(allows(standard, "b1", "a3"));
        assertFalse(allows(standard, "g1", "g3"));
    }

    @Test
    void king_moves_one_square() {
        Board board = board("wKe1");
        assertTrue(allows(board, "e1", "e2"));
        assertTrue(allows(board, "e1", "f2"));
        assertFalse(allows(board, "e1", "e3"));
        assertFalse(allows(board, "e1", "g1"));
    }

    @Test
    void nothing_moves_from_an_empty_square() {
        assertFalse(allows(board("wKe1"), "a1", "a2"));
    }
}
