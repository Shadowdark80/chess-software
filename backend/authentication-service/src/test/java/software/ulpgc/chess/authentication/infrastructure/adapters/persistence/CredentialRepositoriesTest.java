package software.ulpgc.chess.authentication.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.authentication.architecture.model.Credential;
import software.ulpgc.chess.authentication.architecture.ports.out.CredentialRepositoryPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CredentialRepositoriesTest {
    private final Credential ana = new Credential(UUID.randomUUID(), "Ana", "pbkdf2-sha256$1$c2FsdA==$aGFzaA==", Instant.parse("2026-12-18T11:00:00Z"));
    private final Database database = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");

    @Test
    void in_memory_repository_saves_and_finds() {
        assertSavesAndFinds(new InMemoryCredentialRepository());
    }

    @Test
    void jdbc_repository_saves_and_finds_and_survives_a_restart() {
        assertSavesAndFinds(new JdbcCredentialRepository(database));
        assertEquals(Optional.of(ana), new JdbcCredentialRepository(database).findByUsername("ana"));
    }

    @Test
    void jdbc_repository_enforces_unique_usernames() {
        JdbcCredentialRepository repository = new JdbcCredentialRepository(database);
        repository.save(ana);
        Credential clone = new Credential(UUID.randomUUID(), "ANA", "other", ana.createdAt());
        assertThrows(RuntimeException.class, () -> repository.save(clone));
    }

    @Test
    void database_failures_are_reported() {
        Database broken = new Database("jdbc:h2:mem:broken;IFEXISTS=TRUE", "sa", "");
        RuntimeException error = assertThrows(RuntimeException.class, () -> new JdbcCredentialRepository(broken));
        assertTrue(error.getMessage().startsWith("Database error"));
    }

    private void assertSavesAndFinds(CredentialRepositoryPort repository) {
        repository.save(ana);
        assertEquals(Optional.of(ana), repository.findByUsername("ANA"));
        assertEquals(Optional.empty(), repository.findByUsername("bob"));
    }
}
