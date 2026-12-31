package software.ulpgc.chess.realtime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.realtime.architecture.domain.BroadcastUseCase;
import software.ulpgc.chess.realtime.infrastructure.adapters.http.RealtimeHttpServer;

import java.time.Duration;
import java.util.Optional;

public class Main {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static void main(String[] args) {
        Duration pingEvery = Duration.ofSeconds(Long.parseLong(env("PING_SECONDS").orElse("20")));
        new RealtimeHttpServer(new BroadcastUseCase(), GSON, pingEvery).start(Integer.parseInt(env("PORT").orElse("8085")));
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
