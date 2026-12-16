package software.ulpgc.chess.player;

import com.google.gson.GsonBuilder;
import software.ulpgc.chess.player.architecture.domain.PlayerUseCase;
import software.ulpgc.chess.player.architecture.ports.out.PlayerRepositoryPort;
import software.ulpgc.chess.player.infrastructure.adapters.http.PlayerHttpServer;
import software.ulpgc.chess.player.infrastructure.adapters.persistence.Database;
import software.ulpgc.chess.player.infrastructure.adapters.persistence.InMemoryPlayerRepository;
import software.ulpgc.chess.player.infrastructure.adapters.persistence.JdbcPlayerRepository;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {
        PlayerUseCase players = new PlayerUseCase(repository(), UUID::randomUUID, Clock.systemUTC());
        new PlayerHttpServer(players, new GsonBuilder().disableHtmlEscaping().create()).start(Integer.parseInt(env("PORT").orElse("8080")));
    }

    private static PlayerRepositoryPort repository() {
        return env("DB_URL")
                .<PlayerRepositoryPort>map(url -> new JdbcPlayerRepository(new Database(url, env("DB_USER").orElse(""), env("DB_PASSWORD").orElse(""))))
                .orElseGet(InMemoryPlayerRepository::new);
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
