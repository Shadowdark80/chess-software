package software.ulpgc.chess.history.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.model.GameResult;
import software.ulpgc.chess.history.architecture.model.Move;
import software.ulpgc.chess.history.architecture.model.Outcome;
import software.ulpgc.chess.history.architecture.model.Player;
import software.ulpgc.chess.history.architecture.ports.out.FinishedGameRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinishedGameRepositoriesTest {
    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final Player carla = new Player("c", "Carla");
    private final FinishedGame foolsMate = new FinishedGame("g1", ana, bob,
            List.of(new Move(1, "f2", "f3"), new Move(2, "e7", "e5"), new Move(3, "g2", "g4"), new Move(4, "d8", "h4")),
            new GameResult(Outcome.BLACK_WINS, "CHECKMATE"), START, START.plusSeconds(60));
    private final FinishedGame resigned = new FinishedGame("g2", carla, ana, List.of(),
            new GameResult(Outcome.BLACK_WINS, "RESIGNATION"), START, START.plusSeconds(120));
    private final FinishedGame stalemate = new FinishedGame("g3", bob, carla, List.of(new Move(1, "e2", "e4")),
            new GameResult(Outcome.DRAW, "STALEMATE"), START, START.plusSeconds(180));
    private final Database database = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");

    @Test
    void in_memory_repository() {
        assertStoresFinishedGames(new InMemoryFinishedGameRepository());
    }

    @Test
    void jdbc_repository_keeps_the_games_after_a_restart() {
        assertStoresFinishedGames(new JdbcFinishedGameRepository(database));
        FinishedGameRepositoryPort restarted = new JdbcFinishedGameRepository(database);
        assertEquals(Optional.of(foolsMate), restarted.findById("g1"));
        assertEquals(List.of(stalemate, resigned, foolsMate), restarted.findRecent(10));
    }

    @Test
    void database_failures_are_reported() {
        Database broken = new Database("jdbc:h2:mem:broken;IFEXISTS=TRUE", "sa", "");
        RuntimeException error = assertThrows(RuntimeException.class, () -> new JdbcFinishedGameRepository(broken));
        assertTrue(error.getMessage().startsWith("Database error"));
    }

    private void assertStoresFinishedGames(FinishedGameRepositoryPort games) {
        assertTrue(games.insertIfAbsent(foolsMate));
        assertTrue(games.insertIfAbsent(resigned));
        assertTrue(games.insertIfAbsent(stalemate));
        assertFalse(games.insertIfAbsent(foolsMate));
        assertFalse(games.insertIfAbsent(new FinishedGame("g1", ana, carla, List.of(), new GameResult(Outcome.DRAW, "STALEMATE"),
                START, START.plusSeconds(500))));

        assertEquals(Optional.of(foolsMate), games.findById("g1"));
        assertEquals(Optional.empty(), games.findById("missing"));
        assertEquals(List.of(stalemate, resigned, foolsMate), games.findRecent(10));
        assertEquals(List.of(stalemate), games.findRecent(1));
        assertEquals(List.of(resigned, foolsMate), games.findRecentOf("a", 10));
        assertEquals(List.of(stalemate), games.findRecentOf("c", 1));
        assertEquals(List.of(), games.findRecentOf("nobody", 10));
    }
}
