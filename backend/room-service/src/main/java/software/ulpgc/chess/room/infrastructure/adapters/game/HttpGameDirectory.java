package software.ulpgc.chess.room.infrastructure.adapters.game;

import com.google.gson.Gson;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.ports.out.GameDirectoryPort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class HttpGameDirectory implements GameDirectoryPort {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private record PlayerBody(String id, String name) {}

    private record GameBody(String id) {}

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;

    public HttpGameDirectory(String gameServiceUrl, HttpClient client, Gson gson) {
        this.endpoint = URI.create(gameServiceUrl + "/api/games");
        this.client = client;
        this.gson = gson;
    }

    @Override
    public String createGame(Player white, Player black, String playerToken) {
        HttpResponse<String> response = send(gson.toJson(Map.of("whitePlayer", body(white), "blackPlayer", body(black))), playerToken);
        if (response.statusCode() != 201) throw failure("game-service answered " + response.statusCode() + ": " + response.body());
        return gson.fromJson(response.body(), GameBody.class).id();
    }

    private HttpResponse<String> send(String body, String playerToken) {
        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + playerToken)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw unreachable(e);
        }
    }

    private static PlayerBody body(Player player) {
        return new PlayerBody(player.id(), player.name());
    }

    private static UncheckedIOException unreachable(Exception cause) {
        if (cause instanceof InterruptedException) Thread.currentThread().interrupt();
        return new UncheckedIOException("game-service is not available.", new IOException(cause));
    }

    private static UncheckedIOException failure(String message) {
        return new UncheckedIOException(message, new IOException(message));
    }
}
