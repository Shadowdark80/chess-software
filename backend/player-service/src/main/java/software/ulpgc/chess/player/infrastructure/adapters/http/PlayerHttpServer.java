package software.ulpgc.chess.player.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.player.architecture.ports.in.PlayerService;

public class PlayerHttpServer {
    private final Javalin app;

    public PlayerHttpServer(PlayerService service, Gson gson) {
        this.app = Javalin.create(config -> config.showJavalinBanner = false);
        new PlayerController(service, gson).register(app);
        new ErrorHandler(gson).register(app);
    }

    public PlayerHttpServer start(int port) {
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
