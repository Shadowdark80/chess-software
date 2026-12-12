package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CoordinatesTest {

    @Test
    void parses_algebraic_notation() {
        Coordinates square = Coordinates.fromString("e4");
        assertEquals(File.E, square.file());
        assertEquals(Rank.RANK_4, square.rank());
        assertEquals("e4", square.toString());
    }

    @Test
    void accepts_uppercase_files() {
        assertEquals(Coordinates.fromString("a1"), Coordinates.fromString("A1"));
    }

    @Test
    void rejects_notation_with_wrong_length() {
        assertThrows(IllegalArgumentException.class, () -> Coordinates.fromString("e10"));
        assertThrows(IllegalArgumentException.class, () -> Coordinates.fromString("e"));
    }

    @Test
    void rejects_squares_outside_the_board() {
        assertThrows(IllegalArgumentException.class, () -> Coordinates.fromString("i4"));
        assertThrows(IllegalArgumentException.class, () -> Coordinates.fromString("e9"));
        assertThrows(IllegalArgumentException.class, () -> Coordinates.fromString("ex"));
    }

    @Test
    void requires_all_parts() {
        assertThrows(NullPointerException.class, () -> Coordinates.fromString(null));
        assertThrows(NullPointerException.class, () -> new Coordinates(null, Rank.RANK_1));
        assertThrows(NullPointerException.class, () -> new Coordinates(File.A, null));
    }

    @Test
    void offset_moves_inside_the_board() {
        assertEquals(Optional.of(Coordinates.fromString("f6")), Coordinates.fromString("e4").offset(1, 2));
    }

    @Test
    void offset_outside_the_board_is_empty() {
        assertTrue(Coordinates.fromString("h8").offset(1, 0).isEmpty());
        assertTrue(Coordinates.fromString("a1").offset(0, -1).isEmpty());
    }

    @Test
    void lists_the_64_squares() {
        assertEquals(64, Coordinates.all().size());
        assertEquals(64, Coordinates.all().stream().distinct().count());
    }
}
