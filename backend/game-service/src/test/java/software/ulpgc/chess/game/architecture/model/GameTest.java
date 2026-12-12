package software.ulpgc.chess.game.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GameTest {
    private static final Instant START = Instant.parse("2026-12-09T10:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-09T10:05:00Z");
    private final Player ana = new Player("u1", "Ana");
    private final Player bob = new Player("u2", "Bob");
    private final Game game = Game.start("g1", ana, bob, START);

    @Test
    void starts_in_progress_with_white_to_move() {
        assertEquals(GameStatus.IN_PROGRESS, game.status());
        assertEquals(PieceColor.WHITE, game.turn());
        assertEquals(List.of(), game.moves());
        assertEquals(32, game.board().pieces().size());
        assertEquals(Optional.empty(), game.finalResult());
        assertEquals(START, game.createdAt());
        assertFalse(game.isFinished());
    }

    @Test
    void knows_the_color_of_each_player() {
        assertEquals(PieceColor.WHITE, game.colorOf("u1"));
        assertEquals(PieceColor.BLACK, game.colorOf("u2"));
        assertThrows(IllegalStateException.class, () -> game.colorOf("stranger"));
    }

    @Test
    void playing_records_the_move_and_passes_the_turn() {
        Game next = game.play(Move.fromTo("e2", "e4"), LATER);
        assertEquals(List.of(Move.fromTo("e2", "e4")), next.moves());
        assertEquals(PieceColor.BLACK, next.turn());
        assertTrue(next.board().isOccupiedBy(Coordinates.fromString("e4"), PieceColor.WHITE));
        assertEquals(LATER, next.updatedAt());
        assertEquals(START, next.createdAt());
    }

    @Test
    void finishing_stores_the_result() {
        Game finished = game.finish(GameResult.resignation(PieceColor.BLACK), LATER);
        assertEquals(GameStatus.FINISHED, finished.status());
        assertEquals(Optional.of(GameResult.resignation(PieceColor.BLACK)), finished.finalResult());
        assertThrows(IllegalStateException.class, finished::requireInProgress);
        assertSame(game, game.requireInProgress());
    }

    @Test
    void validates_its_data() {
        Board board = game.board();
        assertThrows(IllegalArgumentException.class, () -> Game.start("g1", ana, new Player("u1", "Clone"), START));
        assertThrows(NullPointerException.class, () -> Game.start(null, ana, bob, START));
        assertThrows(NullPointerException.class, () -> Game.start("g1", null, bob, START));
        assertThrows(NullPointerException.class, () -> Game.start("g1", ana, null, START));
        assertThrows(NullPointerException.class, () -> new Game("g1", ana, bob, List.of(), null, null, START, START));
        assertThrows(NullPointerException.class, () -> new Game("g1", ana, bob, List.of(), board, null, null, START));
        assertThrows(NullPointerException.class, () -> new Game("g1", ana, bob, List.of(), board, null, START, null));
        assertThrows(NullPointerException.class, () -> game.finish(null, LATER));
    }
}
