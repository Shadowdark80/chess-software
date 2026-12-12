package software.ulpgc.chess.game.infrastructure.adapters.history;

import com.google.gson.Gson;
import software.ulpgc.chess.game.architecture.dtos.GameResponse;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedPublisher;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class HttpGameFinishedPublisher implements GameFinishedPublisher {
    private static final System.Logger LOG = System.getLogger(HttpGameFinishedPublisher.class.getName());

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;

    public HttpGameFinishedPublisher(String historyServiceUrl, HttpClient client, Gson gson) {
        this.endpoint = URI.create(historyServiceUrl + "/api/history/games");
        this.client = client;
        this.gson = gson;
    }

    @Override
    public void publish(Game finishedGame) {
        send(finishedGame).exceptionally(error -> {
            LOG.log(System.Logger.Level.WARNING, "Could not send game " + finishedGame.id() + " to history-service: " + error.getMessage());
            return null;
        });
    }

    CompletableFuture<HttpResponse<String>> send(Game game) {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(GameResponse.from(game))))
                .build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }
}
