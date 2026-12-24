package software.ulpgc.chess.room.infrastructure.adapters.security;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenVerifierTest {
    private static final String SECRET = "a-test-secret-that-is-long-enough-for-hs256";
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private static final String HS256 = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private final JwtTokenVerifier verifier = new JwtTokenVerifier(SECRET, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void reads_the_player_of_a_valid_token() throws Exception {
        assertEquals(Optional.of(new Player("p1", "Ana")), verifier.playerOf(token(HS256, claims(NOW.plusSeconds(60)), SECRET)));
    }

    @Test
    void rejects_expired_forged_and_malformed_tokens() throws Exception {
        assertEquals(Optional.empty(), verifier.playerOf(token(HS256, claims(NOW), SECRET)));
        assertEquals(Optional.empty(), verifier.playerOf(token(HS256, claims(NOW.plusSeconds(60)), SECRET + "-other")));
        assertEquals(Optional.empty(), verifier.playerOf(token("{\"alg\":\"none\"}", claims(NOW.plusSeconds(60)), SECRET)));
        assertEquals(Optional.empty(), verifier.playerOf("a.b"));
        assertEquals(Optional.empty(), verifier.playerOf("a.b.!!"));
    }

    @Test
    void refuses_short_secrets() {
        assertThrows(IllegalArgumentException.class, () -> new JwtTokenVerifier("short", Clock.systemUTC()));
    }

    private static String claims(Instant expiration) {
        return "{\"sub\":\"p1\",\"username\":\"Ana\",\"iat\":0,\"exp\":" + expiration.getEpochSecond() + "}";
    }

    private static String token(String header, String claims, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String unsigned = encode(header) + "." + encode(claims);
        return unsigned + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(unsigned.getBytes(StandardCharsets.UTF_8)));
    }

    private static String encode(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
