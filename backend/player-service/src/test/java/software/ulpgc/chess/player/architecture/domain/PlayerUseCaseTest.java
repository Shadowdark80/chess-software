package software.ulpgc.chess.player.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.player.architecture.model.Player;
import software.ulpgc.chess.player.infrastructure.adapters.persistence.InMemoryPlayerRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerUseCaseTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-13T16:00:00Z"), ZoneOffset.UTC);
    private final InMemoryPlayerRepository repository = new InMemoryPlayerRepository();
    private final PlayerUseCase players = new PlayerUseCase(repository, () -> ID, CLOCK);

    @Test
    void registers_and_stores_a_player() {
        Player player = players.register("Ana");
        assertEquals(new Player(ID, "Ana", CLOCK.instant()), player);
        assertEquals(Optional.of(player), repository.findById(ID));
    }

    @Test
    void usernames_are_unique_ignoring_case() {
        players.register("Ana");
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> players.register("ANA"));
        assertTrue(error.getMessage().contains("already taken"));
    }

    @Test
    void finds_players_by_id_and_by_username() {
        Player player = players.register("Ana");
        assertEquals(player, players.get(ID.toString()));
        assertEquals(player, players.findByUsername("aNa"));
    }

    @Test
    void reports_missing_players() {
        assertThrows(NoSuchElementException.class, () -> players.get(UUID.randomUUID().toString()));
        assertThrows(NoSuchElementException.class, () -> players.findByUsername("nobody"));
    }

    @Test
    void rejects_incomplete_or_malformed_data() {
        assertThrows(NullPointerException.class, () -> players.register(null));
        assertThrows(IllegalArgumentException.class, () -> players.register("x"));
        assertThrows(NullPointerException.class, () -> players.get(null));
        assertThrows(IllegalArgumentException.class, () -> players.get("not-a-uuid"));
        assertThrows(NullPointerException.class, () -> players.findByUsername(null));
    }
}
