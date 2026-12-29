package software.ulpgc.chess.game.infrastructure.adapters.history;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GameFinishedListenersTest {
    private final Game finished = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), Instant.now())
            .finish(GameResult.resignation(PieceColor.BLACK), Instant.now());
    private final List<String> received = new CopyOnWriteArrayList<>();
    private HttpServer history;

    @AfterEach
    void stop() {
        if (history != null) history.stop(0);
    }

    @Test
    void posts_the_finished_game_to_history_service() throws Exception {
        CompletableFuture<String> request = new CompletableFuture<>();
        startHistory(List.of(201), request);

        listenerTo(historyUrl(), 1).onGameFinished(finished);

        String body = request.get(5, TimeUnit.SECONDS);
        assertTrue(body.startsWith("POST "));
        assertTrue(body.contains("\"id\":\"g1\""));
        assertTrue(body.contains("\"reason\":\"RESIGNATION\""));
    }

    @Test
    void tries_again_while_history_service_answers_server_errors() throws Exception {
        startHistory(List.of(503, 500, 201), new CompletableFuture<>());
        assertEquals(201, listenerTo(historyUrl(), 4).deliver(finished).get(5, TimeUnit.SECONDS));
        assertEquals(3, received.size());
    }

    @Test
    void a_rejected_game_is_not_sent_again() throws Exception {
        startHistory(List.of(400, 201), new CompletableFuture<>());
        assertEquals(400, listenerTo(historyUrl(), 4).deliver(finished).get(5, TimeUnit.SECONDS));
        assertEquals(1, received.size());
        assertDoesNotThrow(() -> listenerTo(historyUrl(), 1).onGameFinished(finished));
    }

    @Test
    void gives_up_after_the_last_attempt_without_breaking_the_game() throws IOException {
        HistoryServiceListener listener = listenerTo("http://localhost:" + freePort(), 2);
        assertDoesNotThrow(() -> listener.onGameFinished(finished));
        ExecutionException error = assertThrows(ExecutionException.class, () -> listener.deliver(finished).get(5, TimeUnit.SECONDS));
        assertInstanceOf(IOException.class, rootOf(error));
    }

    @Test
    void the_default_listener_and_the_logging_listener_can_be_created_and_used() {
        assertDoesNotThrow(() -> new HistoryServiceListener("http://localhost:1", HttpClient.newHttpClient(), new Gson()));
        assertDoesNotThrow(() -> new LoggingGameFinishedListener().onGameFinished(finished));
    }

    private void startHistory(List<Integer> answers, CompletableFuture<String> firstRequest) throws IOException {
        Iterator<Integer> statuses = answers.iterator();
        history = HttpServer.create(new InetSocketAddress(0), 0);
        history.createContext("/api/history/games", exchange -> {
            String request = exchange.getRequestMethod() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            received.add(request);
            firstRequest.complete(request);
            exchange.sendResponseHeaders(statuses.next(), -1);
            exchange.close();
        });
        history.start();
    }

    private String historyUrl() {
        return "http://localhost:" + history.getAddress().getPort();
    }

    private HistoryServiceListener listenerTo(String url, int attempts) {
        return new HistoryServiceListener(url, HttpClient.newHttpClient(), new Gson(), attempts, Duration.ofMillis(10));
    }

    private static Throwable rootOf(Throwable error) {
        return error.getCause() == null ? error : rootOf(error.getCause());
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
