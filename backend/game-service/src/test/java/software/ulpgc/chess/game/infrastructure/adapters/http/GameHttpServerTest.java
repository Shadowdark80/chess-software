package software.ulpgc.chess.game.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.domain.GameUseCase;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.InMemoryGameRepository;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class GameHttpServerTest {
    private static final String NEW_GAME = "{\"whitePlayer\":{\"id\":\"w\",\"name\":\"White\"},\"blackPlayer\":{\"id\":\"b\",\"name\":\"Black\"}}";
    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private final List<Game> published = new ArrayList<>();
    private GameHttpServer server;

    @BeforeEach
    void start() {
        server = new GameHttpServer(new GameUseCase(new InMemoryGameRepository(), published::add, () -> "g1", Clock.systemUTC()), gson).start(0);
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
    void creates_a_game() throws Exception {
        HttpResponse<String> response = post("/api/games", NEW_GAME);
        assertResponse(201, "IN_PROGRESS", response);
        assertEquals("g1", json(response).get("id").getAsString());
    }

    @Test
    void returns_a_game_and_its_moves() throws Exception {
        post("/api/games", NEW_GAME);
        post("/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"e2\",\"to\":\"e4\"}");
        assertResponse(200, "\"turn\":\"BLACK\"", get("/api/games/g1"));
        assertResponse(200, "[{\"number\":1,\"color\":\"WHITE\",\"from\":\"e2\",\"to\":\"e4\"}]", get("/api/games/g1/moves"));
    }

    @Test
    void registers_a_move() throws Exception {
        post("/api/games", NEW_GAME);
        HttpResponse<String> response = post("/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"g1\",\"to\":\"f3\"}");
        assertResponse(200, "\"f3\":\"WHITE_KNIGHT\"", response);
    }

    @Test
    void resigns_a_game_and_publishes_it() throws Exception {
        post("/api/games", NEW_GAME);
        assertResponse(200, "\"outcome\":\"WHITE_WINS\",\"reason\":\"RESIGNATION\"", post("/api/games/g1/resign", "{\"playerId\":\"b\"}"));
        assertEquals(1, published.size());
    }

    @Test
    void incomplete_or_malformed_data_is_a_bad_request() throws Exception {
        assertResponse(400, "whitePlayer is required", post("/api/games", "{\"blackPlayer\":{\"id\":\"b\",\"name\":\"Black\"}}"));
        assertResponse(400, "\"status\":400", post("/api/games", "{not json"));
        assertResponse(400, "Request body is required", post("/api/games", ""));
        post("/api/games", NEW_GAME);
        assertResponse(400, "from is required", post("/api/games/g1/moves", "{\"playerId\":\"w\",\"to\":\"e4\"}"));
        assertResponse(400, "playerId is required", post("/api/games/g1/resign", "{}"));
    }

    @Test
    void unknown_game_is_not_found() throws Exception {
        assertResponse(404, "does not exist", get("/api/games/nope"));
        assertResponse(404, "does not exist", get("/api/games/nope/moves"));
        assertResponse(404, "does not exist", post("/api/games/nope/moves", "{\"playerId\":\"w\",\"from\":\"e2\",\"to\":\"e4\"}"));
    }

    @Test
    void wrong_turn_or_finished_game_is_a_conflict() throws Exception {
        post("/api/games", NEW_GAME);
        assertResponse(409, "not your turn", post("/api/games/g1/moves", "{\"playerId\":\"b\",\"from\":\"e7\",\"to\":\"e5\"}"));
        post("/api/games/g1/resign", "{\"playerId\":\"w\"}");
        assertResponse(409, "already finished", post("/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"e2\",\"to\":\"e4\"}"));
    }

    @Test
    void invalid_moves_and_data_are_unprocessable() throws Exception {
        post("/api/games", NEW_GAME);
        assertResponse(422, "cannot move that way", post("/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"e2\",\"to\":\"e5\"}"));
        assertResponse(422, "Invalid square", post("/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"e22\",\"to\":\"e4\"}"));
        assertResponse(422, "cannot play against themselves",
                post("/api/games", "{\"whitePlayer\":{\"id\":\"w\",\"name\":\"A\"},\"blackPlayer\":{\"id\":\"w\",\"name\":\"B\"}}"));
    }

    @Test
    void unexpected_errors_are_internal_server_errors() {
        assertEquals(500, ErrorHandler.statusOf(new RuntimeException("boom")));
        assertEquals(404, ErrorHandler.statusOf(new NoSuchElementException()));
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

    private JsonObject json(HttpResponse<String> response) {
        return gson.fromJson(response.body(), JsonObject.class);
    }

    private void assertResponse(int status, String fragment, HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains(fragment), response.body());
        assertEquals("application/json", response.headers().firstValue("Content-Type").orElse(""));
    }
}
