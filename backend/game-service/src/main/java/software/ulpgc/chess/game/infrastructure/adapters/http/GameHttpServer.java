package software.ulpgc.chess.game.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.game.architecture.ports.in.GameService;

public class GameHttpServer {
    private final Javalin app;

    public GameHttpServer(GameService service, Gson gson) {
        this.app = Javalin.create(config -> config.showJavalinBanner = false);
        new GameController(service, gson).register(app);
        new ErrorHandler(gson).register(app);
    }

    public GameHttpServer start(int port) {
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
