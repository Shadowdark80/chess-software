package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.game.TestBoards.at;
import static software.ulpgc.chess.game.TestBoards.board;

class BoardTest {
    private final Board standard = BoardFactory.createStandardBoard();

    @Test
    void standard_board_has_32_pieces_in_place() {
        assertEquals(32, standard.pieces().size());
        assertEquals(Optional.of(new Piece(PieceType.KING, PieceColor.WHITE)), standard.pieceAt(at("e1")));
        assertEquals(Optional.of(new Piece(PieceType.QUEEN, PieceColor.BLACK)), standard.pieceAt(at("d8")));
        assertEquals(Optional.of(new Piece(PieceType.KNIGHT, PieceColor.WHITE)), standard.pieceAt(at("g1")));
        assertEquals(Optional.of(new Piece(PieceType.PAWN, PieceColor.BLACK)), standard.pieceAt(at("a7")));
        assertTrue(standard.isEmpty(at("e4")));
    }

    @Test
    void knows_who_occupies_a_square() {
        assertTrue(standard.isOccupiedBy(at("a2"), PieceColor.WHITE));
        assertFalse(standard.isOccupiedBy(at("a2"), PieceColor.BLACK));
        assertFalse(standard.isOccupiedBy(at("a4"), PieceColor.WHITE));
        assertEquals(16, standard.squaresOf(PieceColor.BLACK).size());
    }

    @Test
    void finds_the_king() {
        assertEquals(Optional.of(at("e8")), standard.kingOf(PieceColor.BLACK));
        assertTrue(board("wRa1").kingOf(PieceColor.WHITE).isEmpty());
    }

    @Test
    void checks_the_path_between_squares() {
        assertFalse(standard.isPathClear(Move.fromTo("a1", "a3")));
        assertTrue(standard.isPathClear(Move.fromTo("a2", "a4")));
        assertTrue(board("wRa1").isPathClear(Move.fromTo("a1", "a8")));
        assertFalse(board("wBc1", "wPe3").isPathClear(Move.fromTo("c1", "g5")));
    }

    @Test
    void applying_a_move_returns_a_new_board() {
        Board next = standard.apply(Move.fromTo("e2", "e4"));
        assertTrue(next.isEmpty(at("e2")));
        assertEquals(Optional.of(new Piece(PieceType.PAWN, PieceColor.WHITE)), next.pieceAt(at("e4")));
        assertTrue(standard.isEmpty(at("e4")));
    }

    @Test
    void capturing_replaces_the_piece() {
        Board next = board("wRa1", "bNa8").apply(Move.fromTo("a1", "a8"));
        assertEquals(Set.of(at("a8")), next.pieces().keySet());
        assertEquals(Optional.of(new Piece(PieceType.ROOK, PieceColor.WHITE)), next.pieceAt(at("a8")));
    }

    @Test
    void promotes_pawns_when_applied() {
        assertEquals(Optional.of(new Piece(PieceType.QUEEN, PieceColor.WHITE)), board("wPb7").apply(Move.fromTo("b7", "b8")).pieceAt(at("b8")));
    }

    @Test
    void applying_from_an_empty_square_fails() {
        assertThrows(IllegalArgumentException.class, () -> standard.apply(Move.fromTo("e4", "e5")));
    }

    @Test
    void replays_a_list_of_moves() {
        Board next = standard.applyAll(List.of(Move.fromTo("e2", "e4"), Move.fromTo("e7", "e5")));
        assertTrue(next.isOccupiedBy(at("e4"), PieceColor.WHITE));
        assertTrue(next.isOccupiedBy(at("e5"), PieceColor.BLACK));
        assertEquals(standard, standard.applyAll(List.of()));
    }

    @Test
    void board_is_immutable_and_requires_pieces() {
        assertThrows(NullPointerException.class, () -> new Board(null));
        assertThrows(UnsupportedOperationException.class, () -> standard.pieces().clear());
    }
}
