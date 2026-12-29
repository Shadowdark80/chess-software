package software.ulpgc.chess.game.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.domain.GameFinishedObservable;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GameHttpServerTest {
    private static final String NEW_GAME = "{\"whitePlayer\":{\"id\":\"w\",\"name\":\"White\"},\"blackPlayer\":{\"id\":\"b\",\"name\":\"Black\"}}";
    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private final List<Game> published = new ArrayList<>();
    private GameHttpServer server;

    @BeforeEach
    void start() {
        server = new GameHttpServer(new GameUseCase(new InMemoryGameRepository(), gameFinished(), () -> "g1", Clock.systemUTC()), GameHttpServerTest::fakeVerifier, gson).start(0);
    }

    /** In these tests the token is the player id itself. */
    private static Optional<String> fakeVerifier(String token) {
        return Optional.of(token).filter(id -> !id.equals("expired"));
    }

    private GameFinishedObservable gameFinished() {
        GameFinishedObservable gameFinished = new GameFinishedObservable();
        gameFinished.subscribe(published::add);
        return gameFinished;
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
        HttpResponse<String> response = post("w", "/api/games", NEW_GAME);
        assertResponse(201, "IN_PROGRESS", response);
        assertEquals("g1", json(response).get("id").getAsString());
    }

    @Test
    void returns_a_game_and_its_moves() throws Exception {
        post("w", "/api/games", NEW_GAME);
        post("w", "/api/games/g1/moves", "{\"from\":\"e2\",\"to\":\"e4\"}");
        assertResponse(200, "\"turn\":\"BLACK\"", get("/api/games/g1"));
        assertResponse(200, "[{\"number\":1,\"color\":\"WHITE\",\"from\":\"e2\",\"to\":\"e4\"}]", get("/api/games/g1/moves"));
    }

    @Test
    void registers_a_move() throws Exception {
        post("w", "/api/games", NEW_GAME);
        HttpResponse<String> response = post("w", "/api/games/g1/moves", "{\"from\":\"g1\",\"to\":\"f3\"}");
        assertResponse(200, "\"f3\":\"WHITE_KNIGHT\"", response);
    }

    @Test
    void resigns_a_game_and_publishes_it() throws Exception {
        post("w", "/api/games", NEW_GAME);
        assertResponse(200, "\"outcome\":\"WHITE_WINS\",\"reason\":\"RESIGNATION\"", post("b", "/api/games/g1/resign", "{}"));
        assertEquals(1, published.size());
    }

    @Test
    void incomplete_or_malformed_data_is_a_bad_request() throws Exception {
        assertResponse(400, "whitePlayer is required", post("w", "/api/games", "{\"blackPlayer\":{\"id\":\"b\",\"name\":\"Black\"}}"));
        assertResponse(400, "\"status\":400", post("w", "/api/games", "{not json"));
        assertResponse(400, "Request body is required", post("w", "/api/games", ""));
        post("w", "/api/games", NEW_GAME);
        assertResponse(400, "from is required", post("w", "/api/games/g1/moves", "{\"to\":\"e4\"}"));
        assertResponse(400, "to is required", post("w", "/api/games/g1/moves", "{\"from\":\"e2\"}"));
    }

    @Test
    void unknown_game_is_not_found() throws Exception {
        assertResponse(404, "does not exist", get("/api/games/nope"));
        assertResponse(404, "does not exist", get("/api/games/nope/moves"));
        assertResponse(404, "does not exist", post("w", "/api/games/nope/moves", "{\"from\":\"e2\",\"to\":\"e4\"}"));
    }

    @Test
    void wrong_turn_or_finished_game_is_a_conflict() throws Exception {
        post("w", "/api/games", NEW_GAME);
        assertResponse(409, "not your turn", post("b", "/api/games/g1/moves", "{\"from\":\"e7\",\"to\":\"e5\"}"));
        post("w", "/api/games/g1/resign", "{}");
        assertResponse(409, "already finished", post("w", "/api/games/g1/moves", "{\"from\":\"e2\",\"to\":\"e4\"}"));
    }

    @Test
    void invalid_moves_and_data_are_unprocessable() throws Exception {
        post("w", "/api/games", NEW_GAME);
        assertResponse(422, "cannot move that way", post("w", "/api/games/g1/moves", "{\"from\":\"e2\",\"to\":\"e5\"}"));
        assertResponse(422, "Invalid square", post("w", "/api/games/g1/moves", "{\"from\":\"e22\",\"to\":\"e4\"}"));
        assertResponse(422, "cannot play against themselves",
                post("w", "/api/games", "{\"whitePlayer\":{\"id\":\"w\",\"name\":\"A\"},\"blackPlayer\":{\"id\":\"w\",\"name\":\"B\"}}"));
    }

    @Test
    void acting_needs_a_valid_token() throws Exception {
        String move = "{\"from\":\"e2\",\"to\":\"e4\"}";
        assertResponse(401, "Invalid or expired token", post("expired", "/api/games", NEW_GAME));
        post("w", "/api/games", NEW_GAME);
        assertResponse(401, "Missing header", postWith("Basic dzp3", "/api/games/g1/moves", move));
        assertResponse(401, "Invalid or expired token", post("expired", "/api/games/g1/moves", move));
        assertResponse(401, "Invalid or expired token", post("expired", "/api/games/g1/resign", ""));
        assertResponse(200, "\"moves\":[]", get("/api/games/g1"));
    }

    @Test
    void nobody_can_act_in_the_game_of_others() throws Exception {
        assertResponse(403, "does not play", post("stranger", "/api/games", NEW_GAME));
        post("w", "/api/games", NEW_GAME);
        assertResponse(403, "does not play", post("stranger", "/api/games/g1/moves", "{\"from\":\"e2\",\"to\":\"e4\"}"));
        assertResponse(403, "does not play", post("stranger", "/api/games/g1/resign", ""));
        assertResponse(409, "not your turn", post("b", "/api/games/g1/moves", "{\"playerId\":\"w\",\"from\":\"e2\",\"to\":\"e4\"}"));
    }

    @Test
    void unexpected_errors_are_internal_server_errors() {
        assertEquals(500, ErrorHandler.statusOf(new RuntimeException("boom")));
        assertEquals(404, ErrorHandler.statusOf(new NoSuchElementException()));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String token, String path, String body) throws IOException, InterruptedException {
        return postWith("Bearer " + token, path, body);
    }

    private HttpResponse<String> postWith(String authorization, String path, String body) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).header("Authorization", authorization)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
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
