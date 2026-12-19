package software.ulpgc.chess.authentication.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.authentication.architecture.dtos.CredentialsRequest;
import software.ulpgc.chess.authentication.architecture.dtos.MeResponse;
import software.ulpgc.chess.authentication.architecture.dtos.SessionResponse;
import software.ulpgc.chess.authentication.architecture.model.Session;
import software.ulpgc.chess.authentication.architecture.ports.in.AuthenticationService;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class AuthenticationController {
    private static final String BEARER = "Bearer ";

    private final AuthenticationService service;
    private final Gson gson;

    public AuthenticationController(AuthenticationService service, Gson gson) {
        this.service = service;
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, Map.of("status", "UP")));
        app.post("/api/auth/register", ctx -> reply(ctx, 201, SessionResponse.from(register(read(ctx)))));
        app.post("/api/auth/login", ctx -> reply(ctx, 200, SessionResponse.from(login(read(ctx)))));
        app.get("/api/auth/me", ctx -> reply(ctx, 200, MeResponse.from(service.authenticate(bearerToken(ctx)))));
    }

    private Session register(CredentialsRequest request) {
        return service.register(request.requiredUsername(), request.requiredPassword());
    }

    private Session login(CredentialsRequest request) {
        return service.login(request.requiredUsername(), request.requiredPassword());
    }

    private CredentialsRequest read(Context ctx) {
        return Objects.requireNonNull(gson.fromJson(ctx.body(), CredentialsRequest.class), "Request body is required.");
    }

    private String bearerToken(Context ctx) {
        return Optional.ofNullable(ctx.header("Authorization"))
                .filter(header -> header.startsWith(BEARER))
                .map(header -> header.substring(BEARER.length()))
                .orElseThrow(() -> new SecurityException("Missing header Authorization: Bearer <token>."));
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
