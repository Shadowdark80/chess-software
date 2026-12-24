package software.ulpgc.chess.room.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.room.architecture.ports.in.RoomService;
import software.ulpgc.chess.room.architecture.ports.out.TokenVerifier;

public class RoomHttpServer {
    private final Javalin app;

    public RoomHttpServer(RoomService service, TokenVerifier tokens, Gson gson) {
        this.app = Javalin.create(config -> config.showJavalinBanner = false);
        new RoomController(service, new BearerAuthentication(tokens), gson).register(app);
        new ErrorHandler(gson).register(app);
    }

    public RoomHttpServer start(int port) {
        app.start(port);
        return this;
    }

    public int port() {
        return app.port();
    }

    public void stop() {
        app.stop();
    }
}
