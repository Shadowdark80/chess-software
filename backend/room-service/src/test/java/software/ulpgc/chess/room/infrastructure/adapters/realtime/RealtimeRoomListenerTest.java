package software.ulpgc.chess.room.infrastructure.adapters.realtime;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;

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

class RealtimeRoomListenerTest {
    private final Room playing = Room.createNewRoom(new RoomCode("K7MXQ"), new Player("a", "Ana"), Instant.now())
            .joinedBy(new Player("b", "Bob")).playing("g1");
    private HttpServer realtime;

    @AfterEach
    void stop() {
        if (realtime != null) realtime.stop(0);
    }

    @Test
    void posts_the_room_as_a_notice_of_its_channel() throws Exception {
        CompletableFuture<String> request = startRealtime(202);

        listenerTo(realtimeUrl()).onRoomUpdated(playing);

        String body = request.get(5, TimeUnit.SECONDS);
        assertTrue(body.startsWith("POST {\"channel\":\"rooms\",\"id\":\"K7MXQ\",\"event\":\"ROOM_UPDATED\",\"data\":{\"code\":\"K7MXQ\""));
        assertTrue(body.contains("\"status\":\"PLAYING\",\"gameId\":\"g1\""));
    }

    @Test
    void a_rejected_notice_or_a_stopped_realtime_service_is_only_logged() throws Exception {
        startRealtime(400);
        assertEquals(400, listenerTo(realtimeUrl()).deliver(playing).get(5, TimeUnit.SECONDS));
        assertDoesNotThrow(() -> listenerTo(realtimeUrl()).onRoomUpdated(playing));

        RealtimeRoomListener stopped = listenerTo("http://localhost:" + freePort());
        assertDoesNotThrow(() -> stopped.onRoomUpdated(playing));
        assertThrows(ExecutionException.class, () -> stopped.deliver(playing).get(5, TimeUnit.SECONDS));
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

    private static RealtimeRoomListener listenerTo(String url) {
        return new RealtimeRoomListener(url, HttpClient.newHttpClient(), new Gson());
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
