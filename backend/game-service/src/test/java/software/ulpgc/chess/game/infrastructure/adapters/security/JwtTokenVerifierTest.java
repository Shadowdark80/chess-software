package software.ulpgc.chess.game.infrastructure.adapters.security;

import org.junit.jupiter.api.Test;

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
    private static final Instant NOW = Instant.parse("2026-12-19T18:00:00Z");
    private static final String HS256 = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final String VALID = claims(NOW.plusSeconds(60));
    private final JwtTokenVerifier verifier = new JwtTokenVerifier(SECRET, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void reads_the_player_of_a_valid_token() throws Exception {
        assertEquals(Optional.of("player-1"), verifier.playerIdOf(token(HS256, VALID, SECRET)));
    }

    @Test
    void rejects_expired_tokens() throws Exception {
        assertEquals(Optional.empty(), verifier.playerIdOf(token(HS256, claims(NOW), SECRET)));
    }

    @Test
    void rejects_other_signatures_and_algorithms() throws Exception {
        String[] parts = token(HS256, VALID, SECRET).split("\\.");
        assertEquals(Optional.empty(), verifier.playerIdOf(token(HS256, VALID, SECRET + "-other")));
        assertEquals(Optional.empty(), verifier.playerIdOf(parts[0] + "." + encode(VALID.replace("player-1", "player-2")) + "." + parts[2]));
        assertEquals(Optional.empty(), verifier.playerIdOf(token("{\"alg\":\"none\"}", VALID, SECRET)));
    }

    @Test
    void rejects_malformed_tokens() throws Exception {
        assertEquals(Optional.empty(), verifier.playerIdOf(""));
        assertEquals(Optional.empty(), verifier.playerIdOf("only.two"));
        assertEquals(Optional.empty(), verifier.playerIdOf("a.b.!!"));
        assertEquals(Optional.empty(), verifier.playerIdOf(token(HS256, "not json", SECRET)));
        assertEquals(Optional.empty(), verifier.playerIdOf(token(HS256, "{\"exp\":9999999999}", SECRET)));
    }

    @Test
    void refuses_short_secrets() {
        assertThrows(IllegalArgumentException.class, () -> new JwtTokenVerifier("too-short", Clock.systemUTC()));
    }

    private static String claims(Instant expiration) {
        return "{\"sub\":\"player-1\",\"username\":\"Ana\",\"iat\":0,\"exp\":" + expiration.getEpochSecond() + "}";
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
