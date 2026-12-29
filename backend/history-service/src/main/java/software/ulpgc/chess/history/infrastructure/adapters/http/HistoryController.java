package software.ulpgc.chess.history.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.history.architecture.dtos.ArchiveRequest;
import software.ulpgc.chess.history.architecture.dtos.ArchivedGameResponse;
import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.ports.in.HistoryService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class HistoryController {
    private static final String DEFAULT_LIMIT = "20";

    private final HistoryService service;
    private final Gson gson;

    public HistoryController(HistoryService service, Gson gson) {
        this.service = service;
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, Map.of("status", "UP")));
        app.post("/api/history/games", this::archive);
        app.get("/api/history/games", ctx -> reply(ctx, 200, ArchivedGameResponse.from(recent(ctx))));
        app.get("/api/history/games/{id}", ctx -> reply(ctx, 200, ArchivedGameResponse.from(service.find(ctx.pathParam("id")))));
    }

    private void archive(Context ctx) {
        FinishedGame game = Objects.requireNonNull(gson.fromJson(ctx.body(), ArchiveRequest.class), "A JSON body is required.").toFinishedGame();
        int status = service.archive(game) ? 201 : 200;
        reply(ctx, status, ArchivedGameResponse.from(service.find(game.id())));
    }

    private List<FinishedGame> recent(Context ctx) {
        int limit = Integer.parseInt(Optional.ofNullable(ctx.queryParam("limit")).orElse(DEFAULT_LIMIT));
        return Optional.ofNullable(ctx.queryParam("playerId"))
                .map(playerId -> service.recentOf(playerId, limit))
                .orElseGet(() -> service.recent(limit));
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
