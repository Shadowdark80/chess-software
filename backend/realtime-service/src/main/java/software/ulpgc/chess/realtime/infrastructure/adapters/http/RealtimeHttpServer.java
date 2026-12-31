package software.ulpgc.chess.realtime.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.realtime.architecture.ports.in.BroadcastService;

import java.time.Duration;

public class RealtimeHttpServer {
    private final Javalin app;

    public RealtimeHttpServer(BroadcastService service, Gson gson, Duration pingEvery) {
        this.app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.jetty.modifyWebSocketServletFactory(factory -> factory.setIdleTimeout(pingEvery.multipliedBy(3)));
        });
        new RealtimeController(service, gson, pingEvery).register(app);
        new ErrorHandler(gson).register(app);
    }

    public RealtimeHttpServer start(int port) {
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
