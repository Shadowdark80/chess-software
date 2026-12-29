package software.ulpgc.chess.history.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FinishedGameTest {
    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final GameResult mate = new GameResult(Outcome.BLACK_WINS, "CHECKMATE");
    private final List<Move> foolsMate = List.of(new Move(1, "f2", "f3"), new Move(2, "e7", "e5"), new Move(3, "g2", "g4"), new Move(4, "d8", "h4"));

    @Test
    void a_finished_game_keeps_its_moves_in_order_and_knows_its_players() {
        FinishedGame game = new FinishedGame("g1", ana, bob, foolsMate, mate, START, START.plusSeconds(60));
        assertEquals(4, game.moves().size());
        assertEquals(PieceColor.WHITE, game.moves().get(0).color());
        assertEquals(PieceColor.BLACK, game.moves().get(3).color());
        assertTrue(game.involves("a"));
        assertTrue(game.involves("b"));
        assertFalse(game.involves("c"));
        assertThrows(UnsupportedOperationException.class, () -> game.moves().clear());
    }

    @Test
    void only_finished_and_consistent_games_are_accepted() {
        assertThrows(NullPointerException.class, () -> new FinishedGame("g1", ana, bob, foolsMate, null, START, START));
        assertThrows(IllegalArgumentException.class, () -> new FinishedGame("g1", ana, ana, foolsMate, mate, START, START));
        assertThrows(IllegalArgumentException.class, () -> new FinishedGame("g1", ana, bob, foolsMate, mate, START, START.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new FinishedGame("g1", ana, bob, List.of(new Move(2, "e7", "e5")), mate, START, START));
        assertThrows(NullPointerException.class, () -> new FinishedGame("g1", ana, bob, null, mate, START, START));
    }

    @Test
    void moves_and_results_are_validated() {
        assertThrows(IllegalArgumentException.class, () -> new Move(0, "e2", "e4"));
        assertThrows(IllegalArgumentException.class, () -> new Move(1, "e9", "e4"));
        assertThrows(IllegalArgumentException.class, () -> new Move(1, "e2", "E4"));
        assertThrows(NullPointerException.class, () -> new Move(1, null, "e4"));
        assertThrows(IllegalArgumentException.class, () -> new GameResult(Outcome.DRAW, " "));
        assertThrows(NullPointerException.class, () -> new GameResult(null, "STALEMATE"));
        assertThrows(NullPointerException.class, () -> new Player(null, "Ana"));
        assertThrows(NullPointerException.class, () -> new Player("a", null));
    }
}
