package software.ulpgc.chess.authentication.infrastructure.adapters.security;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.authentication.architecture.model.Password;
import software.ulpgc.chess.authentication.architecture.model.Player;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SecurityAdaptersTest {
    private static final String SECRET = "a-test-secret-that-is-long-enough-for-hs256";
    private static final Instant NOW = Instant.parse("2026-12-18T11:00:00Z");
    private final Player ana = new Player(UUID.randomUUID(), "Ana");
    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);

    private JwtTokenIssuer issuerAt(Instant instant) {
        return new JwtTokenIssuer(SECRET, Duration.ofMinutes(30), Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    void hashes_with_a_random_salt_and_checks_passwords() {
        Password password = new Password("correct-horse");
        String first = hasher.hash(password);
        assertTrue(first.startsWith("pbkdf2-sha256$1000$"));
        assertNotEquals(first, hasher.hash(password));
        assertTrue(hasher.matches(password, first));
        assertFalse(hasher.matches(new Password("wrong-horse"), first));
    }

    @Test
    void stored_hashes_keep_their_own_iterations() {
        String old = new Pbkdf2PasswordHasher(500).hash(new Password("correct-horse"));
        assertTrue(hasher.matches(new Password("correct-horse"), old));
        assertEquals(210_000, Pbkdf2PasswordHasher.DEFAULT_ITERATIONS);
    }

    @Test
    void malformed_hashes_never_match() {
        assertFalse(hasher.matches(new Password("x"), "plain-text"));
        assertFalse(hasher.matches(new Password("x"), "md5$1$a$b"));
    }

    @Test
    void issues_signed_tokens_with_the_player() {
        String token = issuerAt(NOW).issue(ana);
        assertEquals(3, token.split("\\.").length);
        String claims = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertTrue(claims.contains("\"sub\":\"" + ana.id() + "\""));
        assertTrue(claims.contains("\"exp\":" + NOW.plusSeconds(1800).getEpochSecond()));
        assertEquals(Optional.of(ana), issuerAt(NOW).verify(token));
    }

    @Test
    void rejects_expired_tampered_and_malformed_tokens() {
        String token = issuerAt(NOW).issue(ana);
        String[] parts = token.split("\\.");
        String otherClaims = Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":\"" + UUID.randomUUID() + "\",\"username\":\"Mallory\",\"iat\":0,\"exp\":9999999999}").getBytes(StandardCharsets.UTF_8));
        assertEquals(Optional.empty(), issuerAt(NOW.plusSeconds(1800)).verify(token));
        assertEquals(Optional.empty(), issuerAt(NOW).verify(parts[0] + "." + otherClaims + "." + parts[2]));
        assertEquals(Optional.empty(), issuerAt(NOW).verify("e30." + parts[1] + "." + parts[2]));
        assertEquals(Optional.empty(), issuerAt(NOW).verify(parts[0] + "." + parts[1] + ".!!"));
        assertEquals(Optional.empty(), issuerAt(NOW).verify("only.two"));
        assertEquals(Optional.empty(), new JwtTokenIssuer(SECRET + "-other", Duration.ofMinutes(30), Clock.fixed(NOW, ZoneOffset.UTC)).verify(token));
    }

    @Test
    void refuses_short_secrets() {
        assertThrows(IllegalArgumentException.class, () -> new JwtTokenIssuer("too-short", Duration.ofMinutes(1), Clock.systemUTC()));
    }
}
