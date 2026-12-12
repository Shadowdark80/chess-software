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
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GameFinishedPublisherTest {
    private final Game finished = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), Instant.now())
            .finish(GameResult.resignation(PieceColor.BLACK), Instant.now());
    private HttpServer history;

    @AfterEach
    void stop() {
        if (history != null) history.stop(0);
    }

    @Test
    void posts_the_finished_game_to_history_service() throws Exception {
        CompletableFuture<String> received = new CompletableFuture<>();
        history = HttpServer.create(new InetSocketAddress(0), 0);
        history.createContext("/api/history/games", exchange -> {
            received.complete(exchange.getRequestMethod() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(201, -1);
            exchange.close();
        });
        history.start();

        publisherTo("http://localhost:" + history.getAddress().getPort()).publish(finished);

        String request = received.get(5, TimeUnit.SECONDS);
        assertTrue(request.startsWith("POST "));
        assertTrue(request.contains("\"id\":\"g1\""));
        assertTrue(request.contains("\"reason\":\"RESIGNATION\""));
    }

    @Test
    void an_unreachable_history_service_does_not_break_the_game() throws IOException {
        HttpGameFinishedPublisher publisher = publisherTo("http://localhost:" + freePort());
        assertDoesNotThrow(() -> publisher.publish(finished));
        assertThrows(Exception.class, () -> publisher.send(finished).get(5, TimeUnit.SECONDS));
    }

    @Test
    void logging_publisher_only_logs() {
        assertDoesNotThrow(() -> new LoggingGameFinishedPublisher().publish(finished));
    }

    private HttpGameFinishedPublisher publisherTo(String url) {
        return new HttpGameFinishedPublisher(url, HttpClient.newHttpClient(), new Gson());
    }

    private int freePort() throws IOException {
        try (var socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
