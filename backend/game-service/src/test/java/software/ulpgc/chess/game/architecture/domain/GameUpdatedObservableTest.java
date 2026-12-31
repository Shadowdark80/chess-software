package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameStatus;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.Player;
import software.ulpgc.chess.game.architecture.ports.out.GameUpdatedListener;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.InMemoryGameRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameUpdatedObservableTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);
    private final List<Game> updated = new ArrayList<>();
    private final List<Game> finished = new ArrayList<>();
    private final GameUpdatedObservable gameUpdated = new GameUpdatedObservable();
    private final GameFinishedObservable gameFinished = new GameFinishedObservable();
    private final GameUseCase games = new GameUseCase(new InMemoryGameRepository(), gameFinished, gameUpdated, () -> "g1", CLOCK);

    @Test
    void every_change_of_a_game_is_notified_and_only_the_end_reaches_the_finished_listeners() {
        gameUpdated.subscribe(updated::add);
        gameFinished.subscribe(finished::add);

        games.create("w", new Player("w", "White"), new Player("b", "Black"));
        games.move("g1", "w", Move.fromTo("e2", "e4"));
        Game resigned = games.resign("g1", "b");

        assertEquals(List.of(0, 1, 1), updated.stream().map(game -> game.moves().size()).toList());
        assertEquals(GameStatus.FINISHED, updated.getLast().status());
        assertEquals(List.of(resigned), finished);
    }

    @Test
    void a_failing_or_unsubscribed_listener_does_not_break_the_move() {
        GameUpdatedListener broken = game -> {
            throw new IllegalStateException("realtime-service is down");
        };
        GameUpdatedListener leaving = updated::add;
        gameUpdated.subscribe(broken);
        gameUpdated.subscribe(leaving);
        gameUpdated.unsubscribe(leaving);

        games.create("w", new Player("w", "White"), new Player("b", "Black"));

        assertEquals(1, games.move("g1", "w", Move.fromTo("e2", "e4")).moves().size());
        assertTrue(updated.isEmpty());
    }
}
