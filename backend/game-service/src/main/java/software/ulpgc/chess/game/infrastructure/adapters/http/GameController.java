package software.ulpgc.chess.game.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.game.architecture.dtos.CreateGameRequest;
import software.ulpgc.chess.game.architecture.dtos.GameResponse;
import software.ulpgc.chess.game.architecture.dtos.MoveDto;
import software.ulpgc.chess.game.architecture.dtos.MoveRequest;
import software.ulpgc.chess.game.architecture.dtos.ResignRequest;
import software.ulpgc.chess.game.architecture.ports.in.GameService;

import java.util.Map;
import java.util.Objects;

public class GameController {
    private final GameService service;
    private final Gson gson;

    public GameController(GameService service, Gson gson) {
        this.service = service;
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, Map.of("status", "UP")));
        app.post("/api/games", ctx -> reply(ctx, 201, create(read(ctx, CreateGameRequest.class))));
        app.get("/api/games/{id}", ctx -> reply(ctx, 200, GameResponse.from(service.get(ctx.pathParam("id")))));
        app.get("/api/games/{id}/moves", ctx -> reply(ctx, 200, MoveDto.from(service.get(ctx.pathParam("id")).moves())));
        app.post("/api/games/{id}/moves", ctx -> reply(ctx, 200, move(ctx.pathParam("id"), read(ctx, MoveRequest.class))));
        app.post("/api/games/{id}/resign", ctx -> reply(ctx, 200, resign(ctx.pathParam("id"), read(ctx, ResignRequest.class))));
    }

    private GameResponse create(CreateGameRequest request) {
        return GameResponse.from(service.create(request.white(), request.black()));
    }

    private GameResponse move(String gameId, MoveRequest request) {
        return GameResponse.from(service.move(gameId, request.player(), request.toMove()));
    }

    private GameResponse resign(String gameId, ResignRequest request) {
        return GameResponse.from(service.resign(gameId, request.player()));
    }

    private <T> T read(Context ctx, Class<T> type) {
        return Objects.requireNonNull(gson.fromJson(ctx.body(), type), "Request body is required.");
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
