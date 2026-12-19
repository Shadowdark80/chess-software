package software.ulpgc.chess.authentication.infrastructure.adapters.player;

import com.google.gson.Gson;
import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.architecture.ports.out.PlayerDirectoryPort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public class HttpPlayerDirectory implements PlayerDirectoryPort {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final Map<Integer, Function<String, RuntimeException>> ERRORS = Map.of(
            400, IllegalArgumentException::new,
            409, IllegalStateException::new);

    private record PlayerBody(String id, String username) {}

    private record ErrorBody(String message) {}

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;

    public HttpPlayerDirectory(String playerServiceUrl, HttpClient client, Gson gson) {
        this.endpoint = URI.create(playerServiceUrl + "/api/players");
        this.client = client;
        this.gson = gson;
    }

    @Override
    public Player create(String username) {
        HttpResponse<String> response = send(gson.toJson(Map.of("username", username)));
        if (response.statusCode() == 201) return toPlayer(gson.fromJson(response.body(), PlayerBody.class));
        throw errorOf(response);
    }

    private RuntimeException errorOf(HttpResponse<String> response) {
        String message = messageOf(response.body());
        return Optional.ofNullable(ERRORS.get(response.statusCode()))
                .map(error -> error.apply(message))
                .orElseGet(() -> unavailable("player-service answered " + response.statusCode() + ": " + message));
    }

    private HttpResponse<String> send(String body) {
        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw unreachable(e);
        }
    }

    private String messageOf(String body) {
        try {
            return Optional.ofNullable(gson.fromJson(body, ErrorBody.class)).map(ErrorBody::message).orElse(body);
        } catch (RuntimeException notJson) {
            return body;
        }
    }

    private static Player toPlayer(PlayerBody body) {
        return new Player(UUID.fromString(body.id()), body.username());
    }

    private static UncheckedIOException unreachable(Exception cause) {
        if (cause instanceof InterruptedException) Thread.currentThread().interrupt();
        return new UncheckedIOException("player-service is not available.", new IOException(cause));
    }

    private static UncheckedIOException unavailable(String message) {
        return new UncheckedIOException(message, new IOException(message));
    }
}
