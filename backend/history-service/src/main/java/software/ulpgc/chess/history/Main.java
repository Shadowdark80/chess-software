package software.ulpgc.chess.history;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.history.architecture.domain.HistoryUseCase;
import software.ulpgc.chess.history.architecture.ports.out.FinishedGameRepositoryPort;
import software.ulpgc.chess.history.infrastructure.adapters.http.HistoryHttpServer;
import software.ulpgc.chess.history.infrastructure.adapters.persistence.Database;
import software.ulpgc.chess.history.infrastructure.adapters.persistence.InMemoryFinishedGameRepository;
import software.ulpgc.chess.history.infrastructure.adapters.persistence.JdbcFinishedGameRepository;

import java.util.Optional;

public class Main {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static void main(String[] args) {
        new HistoryHttpServer(new HistoryUseCase(repository()), GSON).start(Integer.parseInt(env("PORT").orElse("8084")));
    }

    private static FinishedGameRepositoryPort repository() {
        return env("DB_URL")
                .<FinishedGameRepositoryPort>map(url -> new JdbcFinishedGameRepository(new Database(url, env("DB_USER").orElse(""), env("DB_PASSWORD").orElse(""))))
                .orElseGet(InMemoryFinishedGameRepository::new);
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
