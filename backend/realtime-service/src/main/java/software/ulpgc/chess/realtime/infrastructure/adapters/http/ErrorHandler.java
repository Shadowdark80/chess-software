package software.ulpgc.chess.realtime.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.websocket.WsCloseStatus;
import software.ulpgc.chess.realtime.architecture.dtos.ErrorResponse;

import java.util.Map;

public class ErrorHandler {
    private static final Map<Class<? extends Exception>, Integer> STATUS_BY_ERROR = Map.of(
            NullPointerException.class, 400,
            JsonParseException.class, 400,
            IllegalArgumentException.class, 400);

    private final Gson gson;

    public ErrorHandler(Gson gson) {
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.exception(Exception.class, this::handle);
        app.wsException(IllegalArgumentException.class, (error, ctx) -> ctx.closeSession(WsCloseStatus.POLICY_VIOLATION, error.getMessage()));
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
