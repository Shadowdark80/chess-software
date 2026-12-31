package software.ulpgc.chess.realtime.infrastructure.adapters.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.realtime.architecture.domain.BroadcastUseCase;
import software.ulpgc.chess.realtime.architecture.model.Channel;
import software.ulpgc.chess.realtime.architecture.model.Notice;
import software.ulpgc.chess.realtime.architecture.ports.in.BroadcastService;
import software.ulpgc.chess.realtime.architecture.ports.out.Subscriber;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class RealtimeHttpServerTest {
    private static final String GAME = "{\"id\":\"g1\",\"status\":\"IN_PROGRESS\",\"moves\":[{\"number\":1,\"from\":\"e2\",\"to\":\"e4\"}],\"turn\":\"BLACK\"}";

    private final HttpClient client = HttpClient.newHttpClient();
    private final BroadcastService broadcast = new BroadcastUseCase();
    private RealtimeHttpServer server;

    @BeforeEach
    void start() {
        server = new RealtimeHttpServer(broadcast, new Gson(), Duration.ofMillis(200)).start(0);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void a_notice_posted_by_game_service_reaches_the_clients_of_that_game_untouched() throws Exception {
        Client white = connect("/ws/games/g1");
        Client spectator = connect("/ws/games/g1");
        Client otherGame = connect("/ws/games/g2");
        waitUntil(() -> broadcast.connections() == 3);

        HttpResponse<String> published = post("{\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\",\"data\":" + GAME + "}");

        assertEquals(202, published.statusCode());
        assertEquals("{\"delivered\":2}", published.body());
        String expected = "{\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\",\"data\":" + GAME + "}";
        assertEquals(expected, white.next());
        assertEquals(expected, spectator.next());
        assertNull(otherGame.messages.poll(300, TimeUnit.MILLISECONDS));
    }

    @Test
    void a_closed_connection_is_forgotten_and_the_server_keeps_idle_connections_alive_with_pings() throws Exception {
        Client room = connect("/ws/rooms/K7MXQ");
        waitUntil(() -> broadcast.connections() == 1);
        assertTrue(room.pinged.get(3, TimeUnit.SECONDS));
        assertTrue(get("/health").body().contains("\"connections\":1"));

        room.socket.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(3, TimeUnit.SECONDS);
        waitUntil(() -> broadcast.connections() == 0);
        assertEquals("{\"delivered\":0}", post("{\"channel\":\"rooms\",\"id\":\"K7MXQ\",\"event\":\"ROOM_UPDATED\",\"data\":{}}").body());
    }

    @Test
    void an_unknown_channel_is_closed_with_a_policy_violation() throws Exception {
        Client wrong = connect("/ws/players/ana");
        assertEquals(1008, wrong.closedWith.get(3, TimeUnit.SECONDS));
        assertEquals(0, broadcast.connections());
    }

    @Test
    void invalid_notices_are_answered_with_400_and_unexpected_errors_with_500() throws Exception {
        assertError(400, "A JSON body is required.", post(""));
        assertError(400, "data is required.", post("{\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\"}"));
        assertError(400, "id must be a text.", post("{\"channel\":\"games\",\"id\":{},\"event\":\"GAME_UPDATED\",\"data\":{}}"));
        assertError(400, "Unknown channel players: use games or rooms.", post("{\"channel\":\"players\",\"id\":\"a\",\"event\":\"X\",\"data\":{}}"));
        assertEquals(400, post("[1, 2").statusCode());

        server.stop();
        server = new RealtimeHttpServer(new BrokenBroadcast(), new Gson(), Duration.ofSeconds(20)).start(0);
        assertError(500, "Unexpected error.", post("{\"channel\":\"games\",\"id\":\"g1\",\"event\":\"GAME_UPDATED\",\"data\":{}}"));
    }

    private void assertError(int status, String message, HttpResponse<String> response) {
        assertEquals(status, response.statusCode());
        assertEquals("{\"status\":" + status + ",\"message\":\"" + message + "\"}", response.body());
    }

    private HttpResponse<String> post(String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + "/notices"))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private Client connect(String path) throws Exception {
        Client listener = new Client();
        listener.socket = client.newWebSocketBuilder().buildAsync(URI.create("ws://localhost:" + server.port() + path), listener).get(3, TimeUnit.SECONDS);
        return listener;
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) Thread.sleep(20);
        assertTrue(condition.getAsBoolean());
    }

    private static final class Client implements WebSocket.Listener {
        private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final CompletableFuture<Boolean> pinged = new CompletableFuture<>();
        private final CompletableFuture<Integer> closedWith = new CompletableFuture<>();
        private final StringBuilder partial = new StringBuilder();
        private WebSocket socket;

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partial.append(data);
            if (last) {
                messages.add(partial.toString());
                partial.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onPing(WebSocket webSocket, ByteBuffer message) {
            pinged.complete(true);
            return WebSocket.Listener.super.onPing(webSocket, message);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            closedWith.complete(statusCode);
            return null;
        }

        String next() throws InterruptedException {
            return messages.poll(3, TimeUnit.SECONDS);
        }
    }

    private static final class BrokenBroadcast implements BroadcastService {
        @Override
        public void subscribe(Channel channel, Subscriber subscriber) {
        }

        @Override
        public void unsubscribe(Channel channel, Subscriber subscriber) {
        }

        @Override
        public int publish(Notice notice) {
            throw new IllegalStateException("broken");
        }

        @Override
        public int connections() {
            return 0;
        }
    }
}
