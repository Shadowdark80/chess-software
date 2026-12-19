package software.ulpgc.chess.authentication.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.authentication.architecture.dtos.ErrorResponse;

import java.io.UncheckedIOException;
import java.util.Map;

public class ErrorHandler {
    private static final Map<Class<? extends Exception>, Integer> STATUS_BY_ERROR = Map.of(
            NullPointerException.class, 400,
            JsonParseException.class, 400,
            IllegalArgumentException.class, 400,
            SecurityException.class, 401,
            IllegalStateException.class, 409,
            UncheckedIOException.class, 502);

    private final Gson gson;

    public ErrorHandler(Gson gson) {
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.exception(Exception.class, this::handle);
    }

    static int statusOf(Exception error) {
        return STATUS_BY_ERROR.entrySet().stream()
                .filter(entry -> entry.getKey().isInstance(error))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(500);
    }

    private void handle(Exception error, Context ctx) {
        int status = statusOf(error);
        String message = status == 500 ? "Unexpected error." : error.getMessage();
        ctx.status(status).contentType("application/json").result(gson.toJson(new ErrorResponse(status, message)));
    }
}
