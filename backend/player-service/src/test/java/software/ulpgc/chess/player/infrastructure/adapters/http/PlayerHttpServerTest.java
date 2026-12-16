package software.ulpgc.chess.player.infrastructure.adapters.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.player.architecture.domain.PlayerUseCase;
import software.ulpgc.chess.player.infrastructure.adapters.persistence.InMemoryPlayerRepository;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerHttpServerTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private final HttpClient client = HttpClient.newHttpClient();
    private PlayerHttpServer server;

    @BeforeEach
    void start() {
        server = new PlayerHttpServer(new PlayerUseCase(new InMemoryPlayerRepository(), () -> ID, Clock.systemUTC()), new Gson()).start(0);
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
    void registers_a_player() throws Exception {
        assertResponse(201, "\"id\":\"" + ID + "\",\"username\":\"Ana\"", post("/api/players", "{\"username\":\"Ana\"}"));
    }

    @Test
    void finds_a_player_by_id_and_by_username() throws Exception {
        post("/api/players", "{\"username\":\"Ana\"}");
        assertResponse(200, "\"username\":\"Ana\"", get("/api/players/" + ID));
        assertResponse(200, "\"id\":\"" + ID + "\"", get("/api/players?username=ana"));
    }

    @Test
    void bad_requests() throws Exception {
        assertResponse(400, "username is required", post("/api/players", "{}"));
        assertResponse(400, "Request body is required", post("/api/players", ""));
        assertResponse(400, "\"status\":400", post("/api/players", "{oops"));
        assertResponse(400, "Invalid username", post("/api/players", "{\"username\":\"a b\"}"));
        assertResponse(400, "Query parameter username is required", get("/api/players"));
        assertResponse(400, "\"status\":400", get("/api/players/not-a-uuid"));
    }

    @Test
    void unknown_players_are_not_found() throws Exception {
        assertResponse(404, "does not exist", get("/api/players/" + UUID.randomUUID()));
        assertResponse(404, "does not exist", get("/api/players?username=nobody"));
    }

    @Test
    void duplicated_usernames_are_a_conflict() throws Exception {
        post("/api/players", "{\"username\":\"Ana\"}");
        assertResponse(409, "already taken", post("/api/players", "{\"username\":\"ANA\"}"));
    }

    @Test
    void unexpected_errors_are_internal_server_errors() {
        assertEquals(500, ErrorHandler.statusOf(new RuntimeException("boom")));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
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
