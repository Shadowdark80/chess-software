package software.ulpgc.chess.authentication.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {
    private static final UUID ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-18T11:00:00Z");

    @Test
    void passwords_need_between_8_and_64_characters() {
        assertDoesNotThrow(() -> new Password("12345678").requireStrongEnough());
        assertDoesNotThrow(() -> new Password("x".repeat(64)).requireStrongEnough());
        assertThrows(IllegalArgumentException.class, () -> new Password("1234567").requireStrongEnough());
        assertThrows(IllegalArgumentException.class, () -> new Password("x".repeat(65)).requireStrongEnough());
        assertThrows(NullPointerException.class, () -> new Password(null));
    }

    @Test
    void passwords_and_hashes_never_show_up_in_text() {
        assertFalse(new Password("secret-value").toString().contains("secret-value"));
        assertFalse(new Credential(ID, "Ana", "the-hash", NOW).toString().contains("the-hash"));
    }

    @Test
    void credentials_follow_the_username_rule_of_player_service() {
        Credential credential = new Credential(ID, "Ana_1", "hash", NOW);
        assertEquals(new Player(ID, "Ana_1"), credential.player());
        assertEquals("ana_1", Credential.normalize("ANA_1"));
        assertThrows(IllegalArgumentException.class, () -> new Credential(ID, "a b", "hash", NOW));
        assertThrows(NullPointerException.class, () -> new Credential(ID, null, "hash", NOW));
        assertThrows(NullPointerException.class, () -> new Credential(null, "Ana", "hash", NOW));
        assertThrows(NullPointerException.class, () -> new Credential(ID, "Ana", null, NOW));
        assertThrows(NullPointerException.class, () -> new Credential(ID, "Ana", "hash", null));
    }

    @Test
    void players_and_sessions_require_their_data() {
        assertThrows(NullPointerException.class, () -> new Player(null, "Ana"));
        assertThrows(NullPointerException.class, () -> new Player(ID, null));
        assertThrows(NullPointerException.class, () -> new Session(null, new Player(ID, "Ana")));
        assertThrows(NullPointerException.class, () -> new Session("token", null));
    }
}
