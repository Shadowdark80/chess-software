package software.ulpgc.chess.game.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;
import software.ulpgc.chess.game.architecture.ports.out.GameRepositoryPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcGameRepositoryTest {
    private static final Instant START = Instant.parse("2026-12-09T12:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-09T12:10:00Z");
    private final Database database = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
    private final GameRepositoryPort repository = new JdbcGameRepository(database);
    private final Game game = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), START);

    @Test
    void stores_and_reads_a_new_game() {
        repository.save(game);
        assertEquals(Optional.of(game), repository.findById("g1"));
    }

    @Test
    void rebuilds_the_board_by_replaying_the_moves() {
        Game played = game.play(Move.fromTo("e2", "e4"), LATER).play(Move.fromTo("e7", "e5"), LATER);
        repository.save(game);
        repository.save(played);
        Game read = repository.findById("g1").orElseThrow();
        assertEquals(played, read);
        assertEquals(PieceColor.WHITE, read.turn());
    }

    @Test
    void stores_the_result_of_finished_games() {
        Game finished = game.play(Move.fromTo("e2", "e4"), LATER).finish(GameResult.resignation(PieceColor.WHITE), LATER);
        repository.save(finished);
        assertEquals(Optional.of(GameResult.resignation(PieceColor.WHITE)), repository.findById("g1").orElseThrow().finalResult());
    }

    @Test
    void survives_a_restart_of_the_service() {
        repository.save(game.play(Move.fromTo("d2", "d4"), LATER));
        GameRepositoryPort restarted = new JdbcGameRepository(database);
        assertEquals(1, restarted.findById("g1").orElseThrow().moves().size());
    }

    @Test
    void unknown_games_are_empty() {
        assertEquals(Optional.empty(), repository.findById("missing"));
    }

    @Test
    void database_failures_are_reported() {
        Database broken = new Database("jdbc:h2:mem:broken;IFEXISTS=TRUE", "sa", "");
        RuntimeException error = assertThrows(RuntimeException.class, () -> new JdbcGameRepository(broken));
        assertTrue(error.getMessage().startsWith("Database error"));
    }
}
