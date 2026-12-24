package software.ulpgc.chess.room.infrastructure.adapters.security;

import com.google.gson.Gson;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.ports.out.TokenVerifier;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;

public class JwtTokenVerifier implements TokenVerifier {
    public static final int MIN_SECRET_BYTES = 32;
    private static final String ALGORITHM = "HmacSHA256";

    private record Header(String alg) {}

    private record Claims(String sub, String username, long exp) {}

    private final SecretKeySpec key;
    private final Clock clock;
    private final Gson gson = new Gson();

    public JwtTokenVerifier(String secret, Clock clock) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES)
            throw new IllegalArgumentException("TOKEN_SECRET must have at least " + MIN_SECRET_BYTES + " bytes.");
        this.key = new SecretKeySpec(bytes, ALGORITHM);
        this.clock = clock;
    }

    @Override
    public Optional<Player> playerOf(String token) {
        try {
            return Optional.of(token.split("\\."))
                    .filter(parts -> parts.length == 3)
                    .filter(this::isSigned)
                    .map(parts -> read(parts[1], Claims.class))
                    .filter(claims -> claims.exp() > clock.instant().getEpochSecond())
                    .map(claims -> new Player(claims.sub(), claims.username()));
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }

    private boolean isSigned(String[] parts) {
        return MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), decode(parts[2]))
                && "HS256".equals(read(parts[0], Header.class).alg());
    }

    private <T> T read(String part, Class<T> type) {
        return gson.fromJson(new String(decode(part), StandardCharsets.UTF_8), type);
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available in this JVM.", e);
        }
    }

    private static byte[] decode(String text) {
        return Base64.getUrlDecoder().decode(text);
    }
}
