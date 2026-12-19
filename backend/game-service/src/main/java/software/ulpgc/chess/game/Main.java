package software.ulpgc.chess.game;

import com.google.gson.Gson;
import software.ulpgc.chess.game.architecture.domain.GameUseCase;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedPublisher;
import software.ulpgc.chess.game.architecture.ports.out.GameRepositoryPort;
import software.ulpgc.chess.game.infrastructure.adapters.history.HttpGameFinishedPublisher;
import software.ulpgc.chess.game.infrastructure.adapters.history.LoggingGameFinishedPublisher;
import software.ulpgc.chess.game.infrastructure.adapters.http.GameHttpServer;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.Database;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.InMemoryGameRepository;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.JdbcGameRepository;
import software.ulpgc.chess.game.infrastructure.adapters.security.JwtTokenVerifier;

import java.net.http.HttpClient;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

public class Main {
    private static final Gson GSON = new Gson();

    public static void main(String[] args) {
        GameUseCase games = new GameUseCase(repository(), publisher(), () -> UUID.randomUUID().toString(), Clock.systemUTC());
        new GameHttpServer(games, new JwtTokenVerifier(tokenSecret(), Clock.systemUTC()), GSON).start(Integer.parseInt(env("PORT").orElse("8080")));
    }

    private static String tokenSecret() {
        return env("TOKEN_SECRET").orElseThrow(() -> new IllegalStateException(
                "TOKEN_SECRET is not set: use the same value as authentication-service."));
    }

    private static GameRepositoryPort repository() {
        return env("DB_URL")
                .<GameRepositoryPort>map(url -> new JdbcGameRepository(new Database(url, env("DB_USER").orElse(""), env("DB_PASSWORD").orElse(""))))
                .orElseGet(InMemoryGameRepository::new);
    }

    private static GameFinishedPublisher publisher() {
        return env("HISTORY_SERVICE_URL")
                .<GameFinishedPublisher>map(url -> new HttpGameFinishedPublisher(url, HttpClient.newHttpClient(), GSON))
                .orElseGet(LoggingGameFinishedPublisher::new);
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
