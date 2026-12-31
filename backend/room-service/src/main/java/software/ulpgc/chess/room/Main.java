package software.ulpgc.chess.room;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.room.architecture.domain.RoomUpdatedObservable;
import software.ulpgc.chess.room.architecture.domain.RoomUseCase;
import software.ulpgc.chess.room.architecture.ports.out.RoomRepositoryPort;
import software.ulpgc.chess.room.infrastructure.adapters.codes.RandomRoomCodes;
import software.ulpgc.chess.room.infrastructure.adapters.game.HttpGameDirectory;
import software.ulpgc.chess.room.infrastructure.adapters.http.RoomHttpServer;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.Database;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.InMemoryRoomRepository;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.JdbcRoomRepository;
import software.ulpgc.chess.room.infrastructure.adapters.realtime.RealtimeRoomListener;
import software.ulpgc.chess.room.infrastructure.adapters.security.JwtTokenVerifier;

import java.net.http.HttpClient;
import java.time.Clock;
import java.util.Optional;

public class Main {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static void main(String[] args) {
        RoomUseCase rooms = new RoomUseCase(repository(),
                new HttpGameDirectory(env("GAME_SERVICE_URL").orElse("http://localhost:8080"), HttpClient.newHttpClient(), GSON),
                new RandomRoomCodes(), Clock.systemUTC(), roomUpdated());
        new RoomHttpServer(rooms, new JwtTokenVerifier(tokenSecret(), Clock.systemUTC()), GSON)
                .start(Integer.parseInt(env("PORT").orElse("8083")));
    }

    private static String tokenSecret() {
        return env("TOKEN_SECRET").orElseThrow(() -> new IllegalStateException(
                "TOKEN_SECRET is not set: use the same value as authentication-service."));
    }

    private static RoomRepositoryPort repository() {
        return env("DB_URL")
                .<RoomRepositoryPort>map(url -> new JdbcRoomRepository(new Database(url, env("DB_USER").orElse(""), env("DB_PASSWORD").orElse(""))))
                .orElseGet(InMemoryRoomRepository::new);
    }

    private static RoomUpdatedObservable roomUpdated() {
        RoomUpdatedObservable roomUpdated = new RoomUpdatedObservable();
        env("REALTIME_SERVICE_URL").ifPresent(url -> roomUpdated.subscribe(new RealtimeRoomListener(url, HttpClient.newHttpClient(), GSON)));
        return roomUpdated;
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
