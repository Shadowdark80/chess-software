package software.ulpgc.chess.history.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.history.architecture.ports.in.HistoryService;

public class HistoryHttpServer {
    private final Javalin app;

    public HistoryHttpServer(HistoryService service, Gson gson) {
        this.app = Javalin.create(config -> config.showJavalinBanner = false);
        new HistoryController(service, gson).register(app);
        new ErrorHandler(gson).register(app);
    }

    public HistoryHttpServer start(int port) {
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
