package software.ulpgc.chess.room.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.room.architecture.dtos.RoomResponse;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.ports.in.RoomService;
import software.ulpgc.chess.room.infrastructure.adapters.http.BearerAuthentication.Caller;

import java.util.Map;

public class RoomController {
    private final RoomService service;
    private final BearerAuthentication authentication;
    private final Gson gson;

    public RoomController(RoomService service, BearerAuthentication authentication, Gson gson) {
        this.service = service;
        this.authentication = authentication;
        this.gson = gson;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> reply(ctx, 200, Map.of("status", "UP")));
        app.get("/api/rooms", ctx -> reply(ctx, 200, RoomResponse.from(service.waiting())));
        app.post("/api/rooms", ctx -> reply(ctx, 201, service.open(authentication.callerOf(ctx).player())));
        app.get("/api/rooms/{code}", ctx -> reply(ctx, 200, service.find(code(ctx))));
        app.post("/api/rooms/{code}/join", ctx -> reply(ctx, 200, join(code(ctx), authentication.callerOf(ctx))));
        app.post("/api/rooms/{code}/close", ctx -> reply(ctx, 200, service.close(code(ctx), authentication.callerOf(ctx).player())));
    }

    private Room join(String code, Caller guest) {
        return service.join(code, guest.player(), guest.token());
    }

    private static String code(Context ctx) {
        return ctx.pathParam("code");
    }

    private void reply(Context ctx, int status, Room room) {
        reply(ctx, status, RoomResponse.from(room));
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json").result(gson.toJson(body));
    }
}
