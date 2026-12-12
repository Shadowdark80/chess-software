package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MoveTest {

    @Test
    void computes_deltas_and_distance() {
        Move move = Move.fromTo("b1", "c3");
        assertEquals(1, move.fileDelta());
        assertEquals(2, move.rankDelta());
        assertEquals(2, move.distance());
        assertEquals("b1-c3", move.toString());
    }

    @Test
    void recognises_move_shapes() {
        assertTrue(Move.fromTo("a1", "a8").isStraight());
        assertTrue(Move.fromTo("a1", "h1").isStraight());
        assertTrue(Move.fromTo("a1", "h8").isDiagonal());
        assertTrue(Move.fromTo("g1", "f3").isKnightJump());
        assertTrue(Move.fromTo("e1", "f2").isKingStep());
        assertFalse(Move.fromTo("a1", "b3").isStraight());
        assertFalse(Move.fromTo("a1", "b3").isDiagonal());
        assertFalse(Move.fromTo("a1", "a3").isKnightJump());
        assertFalse(Move.fromTo("e1", "e3").isKingStep());
    }

    @Test
    void rejects_moves_that_stay_on_the_same_square() {
        assertThrows(IllegalArgumentException.class, () -> Move.fromTo("e2", "e2"));
    }

    @Test
    void requires_both_squares() {
        assertThrows(NullPointerException.class, () -> new Move(null, Coordinates.fromString("e4")));
        assertThrows(NullPointerException.class, () -> new Move(Coordinates.fromString("e4"), null));
    }
}
