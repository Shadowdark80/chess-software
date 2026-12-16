package software.ulpgc.chess.player.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.player.architecture.dtos.ErrorResponse;

import java.util.Map;
import java.util.NoSuchElementException;

public class ErrorHandler {
    private static final Map<Class<? extends Exception>, Integer> STATUS_BY_ERROR = Map.of(
            NullPointerException.class, 400,
            JsonParseException.class, 400,
            NoSuchElementException.class, 404,
            IllegalStateException.class, 409,
            IllegalArgumentException.class, 400);

    private final Gson gson;

    public ErrorHandler(Gson gson) {
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.exception(Exception.class, this::handleStatusError);
    }

    static int statusOf(Exception error) {
        return STATUS_BY_ERROR.entrySet().stream()
                .filter(entry -> entry.getKey().isInstance(error))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(500);
    }

    private void handleStatusError(Exception error, Context ctx) {
        int status = statusOf(error);
        ctx.status(status).contentType("application/json").result(gson.toJson(new ErrorResponse(status, error.getMessage())));
    }
}
