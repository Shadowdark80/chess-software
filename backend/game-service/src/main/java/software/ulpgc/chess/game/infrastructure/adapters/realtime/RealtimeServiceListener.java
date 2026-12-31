package software.ulpgc.chess.game.infrastructure.adapters.realtime;

import com.google.gson.Gson;
import software.ulpgc.chess.game.architecture.dtos.GameResponse;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameUpdatedListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class RealtimeServiceListener implements GameUpdatedListener {
    private static final System.Logger LOG = System.getLogger(RealtimeServiceListener.class.getName());

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;

    public RealtimeServiceListener(String realtimeServiceUrl, HttpClient client, Gson gson) {
        this.endpoint = URI.create(realtimeServiceUrl + "/notices");
        this.client = client;
        this.gson = gson;
    }

    @Override
    public void onGameUpdated(Game game) {
        deliver(game).whenComplete((status, error) -> report(game, status, error));
    }

    CompletableFuture<Integer> deliver(Game game) {
        String body = gson.toJson(new Notice("games", game.id(), "GAME_UPDATED", GameResponse.from(game)));
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(2))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).thenApply(HttpResponse::statusCode);
    }

    private void report(Game game, Integer status, Throwable error) {
        if (error != null) LOG.log(System.Logger.Level.WARNING, "realtime-service did not get game " + game.id() + ": " + error.getMessage());
        else if (status >= 400) LOG.log(System.Logger.Level.WARNING, "realtime-service rejected game " + game.id() + " with status " + status);
    }

    private record Notice(String channel, String id, String event, GameResponse data) {
    }
}
