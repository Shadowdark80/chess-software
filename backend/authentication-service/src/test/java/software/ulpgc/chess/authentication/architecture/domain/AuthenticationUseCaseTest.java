package software.ulpgc.chess.authentication.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.architecture.model.Session;
import software.ulpgc.chess.authentication.architecture.ports.out.PlayerDirectoryPort;
import software.ulpgc.chess.authentication.infrastructure.adapters.persistence.InMemoryCredentialRepository;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.JwtTokenIssuer;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.Pbkdf2PasswordHasher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationUseCaseTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T11:00:00Z"), ZoneOffset.UTC);
    private static final String SECRET = "a-test-secret-that-is-long-enough-for-hs256";

    private final InMemoryCredentialRepository credentials = new InMemoryCredentialRepository();
    private final List<String> created = new ArrayList<>();
    private final PlayerDirectoryPort directory = username -> {
        created.add(username);
        return new Player(ID, username);
    };
    private final JwtTokenIssuer tokens = new JwtTokenIssuer(SECRET, Duration.ofMinutes(30), CLOCK);
    private final AuthenticationUseCase auth = useCase(directory);

    private AuthenticationUseCase useCase(PlayerDirectoryPort players) {
        return new AuthenticationUseCase(credentials, players, new Pbkdf2PasswordHasher(1_000), tokens, CLOCK);
    }

    @Test
    void registers_the_player_and_stores_only_a_hash() {
        Session session = auth.register("Ana", "correct-horse");
        assertEquals(new Player(ID, "Ana"), session.player());
        assertEquals(List.of("Ana"), created);
        String stored = credentials.findByUsername("ana").orElseThrow().passwordHash();
        assertFalse(stored.contains("correct-horse"));
        assertEquals(new Player(ID, "Ana"), auth.authenticate(session.token()));
    }

    @Test
    void a_registered_username_is_a_conflict_without_calling_player_service() {
        auth.register("Ana", "correct-horse");
        assertThrows(IllegalStateException.class, () -> auth.register("ANA", "another-password"));
        assertEquals(1, created.size());
    }

    @Test
    void invalid_data_is_rejected_before_calling_player_service() {
        assertThrows(IllegalArgumentException.class, () -> auth.register("Ana", "short"));
        assertThrows(IllegalArgumentException.class, () -> auth.register("a b", "correct-horse"));
        assertThrows(NullPointerException.class, () -> auth.register(null, "correct-horse"));
        assertThrows(NullPointerException.class, () -> auth.register("Ana", null));
        assertTrue(created.isEmpty());
    }

    @Test
    void player_service_errors_leave_no_credential() {
        AuthenticationUseCase down = useCase(username -> { throw new UncheckedIOException(new IOException("down")); });
        AuthenticationUseCase taken = useCase(username -> { throw new IllegalStateException("Username 'Ana' is already taken."); });
        assertThrows(UncheckedIOException.class, () -> down.register("Ana", "correct-horse"));
        assertThrows(IllegalStateException.class, () -> taken.register("Ana", "correct-horse"));
        assertTrue(credentials.findByUsername("Ana").isEmpty());
    }

    @Test
    void logs_in_with_the_right_password_ignoring_username_case() {
        auth.register("Ana", "correct-horse");
        Session session = auth.login("aNA", "correct-horse");
        assertEquals(new Player(ID, "Ana"), session.player());
        assertEquals(new Player(ID, "Ana"), auth.authenticate(session.token()));
    }

    @Test
    void wrong_password_and_unknown_user_get_the_same_answer() {
        auth.register("Ana", "correct-horse");
        SecurityException wrong = assertThrows(SecurityException.class, () -> auth.login("Ana", "wrong-horse"));
        SecurityException unknown = assertThrows(SecurityException.class, () -> auth.login("Bob", "correct-horse"));
        assertEquals(AuthenticationUseCase.INVALID_LOGIN, wrong.getMessage());
        assertEquals(wrong.getMessage(), unknown.getMessage());
        assertThrows(NullPointerException.class, () -> auth.login(null, "x"));
    }

    @Test
    void rejects_invalid_tokens() {
        SecurityException error = assertThrows(SecurityException.class, () -> auth.authenticate("not.a.token"));
        assertEquals(AuthenticationUseCase.INVALID_TOKEN, error.getMessage());
        assertThrows(NullPointerException.class, () -> auth.authenticate(null));
    }
}
