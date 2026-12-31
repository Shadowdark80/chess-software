package software.ulpgc.chess.game.infrastructure.adapters.realtime;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.Player;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RealtimeServiceListenerTest {
    private final Game game = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), Instant.now());
    private HttpServer realtime;

    @AfterEach
    void stop() {
        if (realtime != null) realtime.stop(0);
    }

    @Test
    void posts_the_game_as_a_notice_of_its_channel() throws Exception {
        CompletableFuture<String> request = startRealtime(202);

        listenerTo(realtimeUrl()).onGameUpdated(game);

        String body = request.get(5, TimeUnit.SECONDS);
        assertTrue(body.startsWith("POST {\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\",\"data\":{\"id\":\"g1\""));
        assertTrue(body.contains("\"status\":\"IN_PROGRESS\""));
    }

    @Test
    void a_rejected_notice_or_a_stopped_realtime_service_does_not_break_the_game() throws Exception {
        startRealtime(400);
        assertEquals(400, listenerTo(realtimeUrl()).deliver(game).get(5, TimeUnit.SECONDS));
        assertDoesNotThrow(() -> listenerTo(realtimeUrl()).onGameUpdated(game));

        RealtimeServiceListener stopped = listenerTo("http://localhost:" + freePort());
        assertDoesNotThrow(() -> stopped.onGameUpdated(game));
        assertThrows(ExecutionException.class, () -> stopped.deliver(game).get(5, TimeUnit.SECONDS));
    }

    private CompletableFuture<String> startRealtime(int status) throws IOException {
        CompletableFuture<String> firstRequest = new CompletableFuture<>();
        realtime = HttpServer.create(new InetSocketAddress(0), 0);
        realtime.createContext("/notices", exchange -> {
            firstRequest.complete(exchange.getRequestMethod() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        realtime.start();
        return firstRequest;
    }

    private String realtimeUrl() {
        return "http://localhost:" + realtime.getAddress().getPort();
    }

    private static RealtimeServiceListener listenerTo(String url) {
        return new RealtimeServiceListener(url, HttpClient.newHttpClient(), new Gson());
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
