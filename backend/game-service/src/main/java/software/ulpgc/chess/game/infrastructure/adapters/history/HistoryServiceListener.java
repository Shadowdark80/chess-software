package software.ulpgc.chess.game.infrastructure.adapters.history;

import com.google.gson.Gson;
import software.ulpgc.chess.game.architecture.dtos.GameResponse;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class HistoryServiceListener implements GameFinishedListener {
    private static final System.Logger LOG = System.getLogger(HistoryServiceListener.class.getName());
    private static final int ATTEMPTS = 6;
    private static final Duration FIRST_WAIT = Duration.ofSeconds(1);

    private final URI endpoint;
    private final HttpClient client;
    private final Gson gson;
    private final int attempts;
    private final Duration firstWait;

    public HistoryServiceListener(String historyServiceUrl, HttpClient client, Gson gson) {
        this(historyServiceUrl, client, gson, ATTEMPTS, FIRST_WAIT);
    }

    HistoryServiceListener(String historyServiceUrl, HttpClient client, Gson gson, int attempts, Duration firstWait) {
        this.endpoint = URI.create(historyServiceUrl + "/api/history/games");
        this.client = client;
        this.gson = gson;
        this.attempts = attempts;
        this.firstWait = firstWait;
    }

    @Override
    public void onGameFinished(Game finishedGame) {
        deliver(finishedGame).whenComplete((status, error) -> report(finishedGame, status, error));
    }

    CompletableFuture<Integer> deliver(Game game) {
        return deliver(gson.toJson(GameResponse.from(game)), 1);
    }

    private CompletableFuture<Integer> deliver(String body, int attempt) {
        return send(body)
                .thenApply(HistoryServiceListener::requireNoServerError)
                .handle((status, error) -> error == null ? CompletableFuture.completedFuture(status) : retry(body, attempt, error))
                .thenCompose(Function.identity());
    }

    private CompletableFuture<Integer> retry(String body, int attempt, Throwable error) {
        if (attempt >= attempts) return CompletableFuture.failedFuture(error);
        long wait = firstWait.toMillis() << (attempt - 1);
        return CompletableFuture.runAsync(() -> {}, CompletableFuture.delayedExecutor(wait, TimeUnit.MILLISECONDS))
                .thenCompose(ignored -> deliver(body, attempt + 1));
    }

    private CompletableFuture<Integer> send(String body) {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(5))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).thenApply(HttpResponse::statusCode);
    }

    private static int requireNoServerError(int status) {
        if (status >= 500) throw new IllegalStateException("history-service answered " + status);
        return status;
    }

    private void report(Game game, Integer status, Throwable error) {
        if (error != null) LOG.log(System.Logger.Level.WARNING, "Game " + game.id() + " could not be sent to history-service after "
                + attempts + " attempts: " + error.getMessage());
        else if (status >= 400) LOG.log(System.Logger.Level.WARNING, "history-service rejected game " + game.id() + " with status " + status);
    }
}
