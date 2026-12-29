package software.ulpgc.chess.history.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.model.GameResult;
import software.ulpgc.chess.history.architecture.model.Move;
import software.ulpgc.chess.history.architecture.model.Outcome;
import software.ulpgc.chess.history.architecture.model.Player;
import software.ulpgc.chess.history.infrastructure.adapters.persistence.InMemoryFinishedGameRepository;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class HistoryUseCaseTest {
    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");
    private final HistoryUseCase history = new HistoryUseCase(new InMemoryFinishedGameRepository());

    @Test
    void archiving_the_same_game_twice_neither_duplicates_nor_overwrites_it() {
        FinishedGame game = game("g1", "a", "b", 60);
        FinishedGame sameIdOtherResult = new FinishedGame("g1", game.whitePlayer(), game.blackPlayer(), List.of(),
                new GameResult(Outcome.DRAW, "STALEMATE"), START, START.plusSeconds(90));

        assertTrue(history.archive(game));
        assertFalse(history.archive(game));
        assertFalse(history.archive(sameIdOtherResult));
        assertEquals(game, history.find("g1"));
        assertEquals(List.of(game), history.recent(20));
    }

    @Test
    void lists_the_most_recent_games_first_and_filters_by_player() {
        FinishedGame first = game("g1", "a", "b", 60);
        FinishedGame second = game("g2", "c", "a", 120);
        FinishedGame third = game("g3", "c", "d", 180);
        List.of(second, first, third).forEach(history::archive);

        assertEquals(List.of(third, second, first), history.recent(20));
        assertEquals(List.of(third, second), history.recent(2));
        assertEquals(List.of(second, first), history.recentOf("a", 20));
        assertEquals(List.of(), history.recentOf("nobody", 20));
    }

    @Test
    void unknown_games_and_invalid_limits_are_rejected() {
        assertThrows(NoSuchElementException.class, () -> history.find("missing"));
        assertThrows(IllegalArgumentException.class, () -> history.recent(0));
        assertThrows(IllegalArgumentException.class, () -> history.recentOf("a", HistoryUseCase.MAX_LIMIT + 1));
        assertDoesNotThrow(() -> history.recent(HistoryUseCase.MAX_LIMIT));
    }

    private static FinishedGame game(String id, String white, String black, int seconds) {
        return new FinishedGame(id, new Player(white, white.toUpperCase()), new Player(black, black.toUpperCase()),
                List.of(new Move(1, "e2", "e4")), new GameResult(Outcome.WHITE_WINS, "RESIGNATION"), START, START.plusSeconds(seconds));
    }
}
