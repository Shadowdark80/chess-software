package software.ulpgc.chess.player.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.player.architecture.dtos.CreatePlayerRequest;
import software.ulpgc.chess.player.architecture.dtos.PlayerResponse;
import software.ulpgc.chess.player.architecture.ports.in.PlayerService;

import java.util.Map;
import java.util.Objects;

public class PlayerController {
    private final PlayerService service;
    private final Gson gson;

    public PlayerController(PlayerService service, Gson gson) {
        this.service = service;
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, Map.of("status", "UP")));
        app.post("/api/players", ctx -> reply(ctx, 201, PlayerResponse.from(service.register(read(ctx).requiredUsername()))));
        app.get("/api/players", ctx -> reply(ctx, 200, PlayerResponse.from(service.findByUsername(usernameParam(ctx)))));
        app.get("/api/players/{id}", ctx -> reply(ctx, 200, PlayerResponse.from(service.get(ctx.pathParam("id")))));
    }

    private CreatePlayerRequest read(Context ctx) {
        return Objects.requireNonNull(gson.fromJson(ctx.body(), CreatePlayerRequest.class), "Request body is required.");
    }

    private String usernameParam(Context ctx) {
        return Objects.requireNonNull(ctx.queryParam("username"), "Query parameter username is required.");
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
