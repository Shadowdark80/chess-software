package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileRankColorTest {

    @Test
    void file_from_letter_and_index() {
        assertEquals(File.C, File.fromChar('c'));
        assertEquals('h', File.H.letter());
        assertEquals(File.B, File.fromIndex(1).orElseThrow());
        assertTrue(File.fromIndex(8).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> File.fromChar('z'));
    }

    @Test
    void rank_from_number_and_index() {
        assertEquals(Rank.RANK_8, Rank.fromInt(8));
        assertEquals(3, Rank.RANK_3.number());
        assertTrue(Rank.fromIndex(-1).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Rank.fromInt(0));
    }

    @Test
    void colors_know_their_direction_and_ranks() {
        assertEquals(1, PieceColor.WHITE.direction());
        assertEquals(-1, PieceColor.BLACK.direction());
        assertEquals(Rank.RANK_2, PieceColor.WHITE.pawnStartRank());
        assertEquals(Rank.RANK_7, PieceColor.BLACK.pawnStartRank());
        assertEquals(Rank.RANK_8, PieceColor.WHITE.promotionRank());
        assertEquals(Rank.RANK_1, PieceColor.BLACK.promotionRank());
    }

    @Test
    void colors_alternate_turns() {
        assertEquals(PieceColor.BLACK, PieceColor.WHITE.opposite());
        assertEquals(PieceColor.WHITE, PieceColor.BLACK.opposite());
        assertEquals(PieceColor.WHITE, PieceColor.toMoveAfter(0));
        assertEquals(PieceColor.BLACK, PieceColor.toMoveAfter(3));
    }
}
