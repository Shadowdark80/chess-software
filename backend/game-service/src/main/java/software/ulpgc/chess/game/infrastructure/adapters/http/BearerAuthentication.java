package software.ulpgc.chess.game.infrastructure.adapters.http;

import io.javalin.http.Context;
import io.javalin.http.UnauthorizedResponse;
import software.ulpgc.chess.game.architecture.ports.out.TokenVerifier;

import java.util.Map;
import java.util.Optional;

public class BearerAuthentication {
    private static final String BEARER = "Bearer ";

    private final TokenVerifier tokens;

    public BearerAuthentication(TokenVerifier tokens) {
        this.tokens = tokens;
    }

    public String playerIdOf(Context ctx) {
        return tokens.playerIdOf(tokenOf(ctx)).orElseThrow(() -> unauthorized("Invalid or expired token."));
    }

    private String tokenOf(Context ctx) {
        return Optional.ofNullable(ctx.header("Authorization"))
                .filter(header -> header.startsWith(BEARER))
                .map(header -> header.substring(BEARER.length()))
                .orElseThrow(() -> unauthorized("Missing header Authorization: Bearer <token>."));
    }

    private static UnauthorizedResponse unauthorized(String message) {
        return new UnauthorizedResponse(message, Map.of());
    }
}
