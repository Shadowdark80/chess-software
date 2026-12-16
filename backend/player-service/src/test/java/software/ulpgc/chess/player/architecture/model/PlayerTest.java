package software.ulpgc.chess.player.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {
    private static final UUID ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-13T16:00:00Z");

    @Test
    void accepts_valid_usernames_and_keeps_them_as_written() {
        Player player = new Player(ID, "Ana_Chess-1", NOW);
        assertEquals("Ana_Chess-1", player.username());
        assertEquals("ana_chess-1", player.normalizedUsername());
        assertDoesNotThrow(() -> new Player(ID, "abc", NOW));
        assertDoesNotThrow(() -> new Player(ID, "a".repeat(20), NOW));
    }

    @Test
    void rejects_invalid_usernames() {
        assertThrows(IllegalArgumentException.class, () -> new Player(ID, "ab", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Player(ID, "a".repeat(21), NOW));
        assertThrows(IllegalArgumentException.class, () -> new Player(ID, "Ana López", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Player(ID, "ana!", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Player(ID, "", NOW));
    }

    @Test
    void requires_every_field() {
        assertThrows(NullPointerException.class, () -> new Player(null, "ana", NOW));
        assertThrows(NullPointerException.class, () -> new Player(ID, null, NOW));
        assertThrows(NullPointerException.class, () -> new Player(ID, "ana", null));
    }

    @Test
    void normalizes_ignoring_case() {
        assertEquals("magnus", Player.normalize("MaGnUs"));
    }
}
