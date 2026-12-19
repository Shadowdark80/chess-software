package software.ulpgc.chess.authentication.infrastructure.adapters.security;

import com.google.gson.Gson;
import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.architecture.ports.out.TokenIssuer;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

public class JwtTokenIssuer implements TokenIssuer {
    public static final int MIN_SECRET_BYTES = 32;
    private static final String ALGORITHM = "HmacSHA256";
    private static final String HEADER = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private record Claims(String sub, String username, long iat, long exp) {}

    private final SecretKeySpec key;
    private final Duration ttl;
    private final Clock clock;
    private final Gson gson = new Gson();

    public JwtTokenIssuer(String secret, Duration ttl, Clock clock) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES)
            throw new IllegalArgumentException("TOKEN_SECRET must have at least " + MIN_SECRET_BYTES + " bytes.");
        this.key = new SecretKeySpec(bytes, ALGORITHM);
        this.ttl = ttl;
        this.clock = clock;
    }

    @Override
    public String issue(Player player) {
        long now = clock.instant().getEpochSecond();
        Claims claims = new Claims(player.id().toString(), player.username(), now, now + ttl.toSeconds());
        String unsigned = HEADER + "." + encode(gson.toJson(claims).getBytes(StandardCharsets.UTF_8));
        return unsigned + "." + encode(sign(unsigned));
    }

    @Override
    public Optional<Player> verify(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3 || !HEADER.equals(parts[0])) return Optional.empty();
        return validClaims(parts).map(claims -> new Player(UUID.fromString(claims.sub()), claims.username()));
    }

    private Optional<Claims> validClaims(String[] parts) {
        try {
            return Optional.of(gson.fromJson(new String(decode(parts[1]), StandardCharsets.UTF_8), Claims.class))
                    .filter(claims -> MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), decode(parts[2])))
                    .filter(claims -> claims.exp() > clock.instant().getEpochSecond());
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available in this JVM.", e);
        }
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] decode(String text) {
        return Base64.getUrlDecoder().decode(text);
    }
}
