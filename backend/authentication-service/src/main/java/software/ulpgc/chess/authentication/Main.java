package software.ulpgc.chess.authentication;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.authentication.architecture.domain.AuthenticationUseCase;
import software.ulpgc.chess.authentication.architecture.ports.out.CredentialRepositoryPort;
import software.ulpgc.chess.authentication.infrastructure.adapters.http.AuthenticationHttpServer;
import software.ulpgc.chess.authentication.infrastructure.adapters.persistence.Database;
import software.ulpgc.chess.authentication.infrastructure.adapters.persistence.InMemoryCredentialRepository;
import software.ulpgc.chess.authentication.infrastructure.adapters.persistence.JdbcCredentialRepository;
import software.ulpgc.chess.authentication.infrastructure.adapters.player.HttpPlayerDirectory;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.JwtTokenIssuer;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.Pbkdf2PasswordHasher;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

public class Main {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public static void main(String[] args) {
        Clock clock = Clock.systemUTC();
        AuthenticationUseCase authentication = new AuthenticationUseCase(repository(),
                new HttpPlayerDirectory(env("PLAYER_SERVICE_URL").orElse("http://localhost:8081"), HttpClient.newHttpClient(), GSON),
                new Pbkdf2PasswordHasher(Pbkdf2PasswordHasher.DEFAULT_ITERATIONS),
                new JwtTokenIssuer(tokenSecret(), Duration.ofMinutes(Long.parseLong(env("TOKEN_TTL_MINUTES").orElse("120"))), clock),
                clock);
        new AuthenticationHttpServer(authentication, GSON).start(Integer.parseInt(env("PORT").orElse("8082")));
    }

    private static String tokenSecret() {
        return env("TOKEN_SECRET").orElseThrow(() -> new IllegalStateException(
                "TOKEN_SECRET is not set: give it a random value of at least 32 characters."));
    }

    private static CredentialRepositoryPort repository() {
        return env("DB_URL")
                .<CredentialRepositoryPort>map(url -> new JdbcCredentialRepository(new Database(url, env("DB_USER").orElse(""), env("DB_PASSWORD").orElse(""))))
                .orElseGet(InMemoryCredentialRepository::new);
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank());
    }
}
