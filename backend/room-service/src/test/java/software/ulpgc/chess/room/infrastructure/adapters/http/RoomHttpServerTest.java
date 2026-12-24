package software.ulpgc.chess.room.infrastructure.adapters.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.domain.RoomUseCase;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.InMemoryRoomRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RoomHttpServerTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private RoomHttpServer server;

    @BeforeEach
    void start() {
        Iterator<String> codes = List.of("AAAAA", "BBBBB").iterator();
        RoomUseCase rooms = new RoomUseCase(new InMemoryRoomRepository(), this::gameService, () -> new RoomCode(codes.next()), Clock.systemUTC());
        server = new RoomHttpServer(rooms, RoomHttpServerTest::fakeVerifier, new Gson()).start(0);
    }

    /** In these tests the token is the name of the player, and "down" makes game-service fail. */
    private static Optional<Player> fakeVerifier(String token) {
        return Optional.of(token).filter(name -> !name.equals("expired")).map(name -> new Player(name.toLowerCase(), name));
    }

    private String gameService(Player white, Player black, String token) {
        if (token.equals("Down")) throw new UncheckedIOException(new IOException("game-service is not available."));
        return "game-of-" + white.name() + "-" + black.name();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void health_check_answers_up() throws Exception {
        assertResponse(200, "UP", get("/health"));
    }

    @Test
    void opens_lists_and_finds_rooms() throws Exception {
        assertResponse(201, "{\"code\":\"AAAAA\",\"host\":{\"id\":\"ana\",\"name\":\"Ana\"},\"status\":\"WAITING\"", post("Ana", "/api/rooms"));
        assertResponse(200, "\"code\":\"AAAAA\"", get("/api/rooms"));
        assertResponse(200, "\"status\":\"WAITING\"", get("/api/rooms/aaaaa"));
    }

    @Test
    void joining_starts_the_game() throws Exception {
        post("Ana", "/api/rooms");
        assertResponse(200, "\"guest\":{\"id\":\"bob\",\"name\":\"Bob\"},\"status\":\"PLAYING\",\"gameId\":\"game-of-Ana-Bob\"", post("Bob", "/api/rooms/AAAAA/join"));
        assertResponse(200, "[]", get("/api/rooms"));
    }

    @Test
    void the_host_closes_the_room() throws Exception {
        post("Ana", "/api/rooms");
        assertResponse(403, "Only the host", post("Bob", "/api/rooms/AAAAA/close"));
        assertResponse(200, "\"status\":\"CLOSED\"", post("Ana", "/api/rooms/AAAAA/close"));
    }

    @Test
    void error_codes() throws Exception {
        assertResponse(401, "Missing header", postWith(null, "/api/rooms"));
        assertResponse(401, "Invalid or expired token", post("expired", "/api/rooms"));
        assertResponse(400, "Invalid room code", get("/api/rooms/abc"));
        assertResponse(404, "does not exist", get("/api/rooms/ZZZZZ"));
        post("Ana", "/api/rooms");
        assertResponse(409, "already have room AAAAA", post("Ana", "/api/rooms"));
        assertResponse(409, "your own room", post("Ana", "/api/rooms/AAAAA/join"));
        assertResponse(502, "game-service is not available", post("Down", "/api/rooms/AAAAA/join"));
        assertResponse(200, "\"status\":\"WAITING\"", get("/api/rooms/AAAAA"));
        post("Bob", "/api/rooms/AAAAA/join");
        assertResponse(409, "not waiting", post("Carla", "/api/rooms/AAAAA/join"));
    }

    @Test
    void unexpected_errors_hide_their_details() {
        assertEquals(500, ErrorHandler.statusOf(new RuntimeException("boom")));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String token, String path) throws IOException, InterruptedException {
        return postWith("Bearer " + token, path);
    }

    private HttpResponse<String> postWith(String authorization, String path) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.noBody());
        if (authorization != null) request.header("Authorization", authorization);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + server.port() + path);
    }

    private void assertResponse(int status, String fragment, HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains(fragment), response.body());
        assertEquals("application/json", response.headers().firstValue("Content-Type").orElse(""));
    }
}
