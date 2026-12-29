package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameFinishedObservableTest {
    private final Game finished = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), Instant.now())
            .finish(GameResult.resignation(PieceColor.BLACK), Instant.now());
    private final GameFinishedObservable observable = new GameFinishedObservable();
    private final List<String> told = new ArrayList<>();

    @Test
    void notifies_every_listener_in_the_order_they_subscribed() {
        observable.subscribe(game -> told.add("history " + game.id()));
        observable.subscribe(game -> told.add("log " + game.id()));
        observable.notifyGameFinished(finished);
        assertEquals(List.of("history g1", "log g1"), told);
    }

    @Test
    void a_listener_that_unsubscribes_is_no_longer_notified() {
        GameFinishedListener history = game -> told.add("history");
        observable.subscribe(history);
        observable.subscribe(game -> told.add("log"));
        observable.unsubscribe(history);
        observable.notifyGameFinished(finished);
        assertEquals(List.of("log"), told);
    }

    @Test
    void a_failing_listener_does_not_stop_the_others() {
        observable.subscribe(game -> told.add("first"));
        observable.subscribe(game -> { throw new IllegalStateException("history-service is down"); });
        observable.subscribe(game -> told.add("third"));
        assertDoesNotThrow(() -> observable.notifyGameFinished(finished));
        assertEquals(List.of("first", "third"), told);
    }

    @Test
    void without_listeners_nothing_happens() {
        assertDoesNotThrow(() -> observable.notifyGameFinished(finished));
    }
}
