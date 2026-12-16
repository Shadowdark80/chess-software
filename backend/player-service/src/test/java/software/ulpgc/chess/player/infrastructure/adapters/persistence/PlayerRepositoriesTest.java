package software.ulpgc.chess.player.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.player.architecture.model.Player;
import software.ulpgc.chess.player.architecture.ports.out.PlayerRepositoryPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerRepositoriesTest {
    private final Player ana = new Player(UUID.randomUUID(), "Ana", Instant.parse("2026-12-13T16:00:00Z"));
    private final Database database = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");

    @Test
    void in_memory_repository_saves_and_finds() {
        assertSavesAndFinds(new InMemoryPlayerRepository());
    }

    @Test
    void jdbc_repository_saves_and_finds() {
        assertSavesAndFinds(new JdbcPlayerRepository(database));
    }

    @Test
    void jdbc_repository_survives_a_restart() {
        new JdbcPlayerRepository(database).save(ana);
        assertEquals(Optional.of(ana), new JdbcPlayerRepository(database).findByUsername("ana"));
    }

    @Test
    void jdbc_repository_enforces_unique_usernames() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(database);
        repository.save(ana);
        Player clone = new Player(UUID.randomUUID(), "ANA", ana.createdAt());
        assertThrows(RuntimeException.class, () -> repository.save(clone));
    }

    @Test
    void database_failures_are_reported() {
        Database broken = new Database("jdbc:h2:mem:broken;IFEXISTS=TRUE", "sa", "");
        RuntimeException error = assertThrows(RuntimeException.class, () -> new JdbcPlayerRepository(broken));
        assertTrue(error.getMessage().startsWith("Database error"));
    }

    private void assertSavesAndFinds(PlayerRepositoryPort repository) {
        repository.save(ana);
        assertEquals(Optional.of(ana), repository.findById(ana.id()));
        assertEquals(Optional.of(ana), repository.findByUsername("ANA"));
        assertEquals(Optional.empty(), repository.findById(UUID.randomUUID()));
        assertEquals(Optional.empty(), repository.findByUsername("bob"));
    }
}
