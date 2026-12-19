package software.ulpgc.chess.authentication.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.authentication.architecture.ports.in.AuthenticationService;

public class AuthenticationHttpServer {
    private final Javalin app;

    public AuthenticationHttpServer(AuthenticationService service, Gson gson) {
        this.app = Javalin.create(config -> config.showJavalinBanner = false);
        new AuthenticationController(service, gson).register(app);
        new ErrorHandler(gson).register(app);
    }

    public AuthenticationHttpServer start(int port) {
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
