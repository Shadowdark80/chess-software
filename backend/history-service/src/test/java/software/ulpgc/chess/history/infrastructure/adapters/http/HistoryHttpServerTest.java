package software.ulpgc.chess.history.infrastructure.adapters.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.history.architecture.domain.HistoryUseCase;
import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.ports.in.HistoryService;
import software.ulpgc.chess.history.infrastructure.adapters.persistence.InMemoryFinishedGameRepository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryHttpServerTest {
    /** A fool's mate exactly as game-service sends it (GameResponse), board included. */
    private static final String FINISHED_GAME = """
            {"id":"g1","whitePlayer":{"id":"a","name":"Ana"},"blackPlayer":{"id":"b","name":"Bob"},"status":"FINISHED",
             "turn":"WHITE","result":{"outcome":"BLACK_WINS","reason":"CHECKMATE"},"board":{"e1":"WHITE_KING","h4":"BLACK_QUEEN"},
             "moves":[{"number":1,"color":"WHITE","from":"f2","to":"f3"},{"number":2,"color":"BLACK","from":"e7","to":"e5"},
                      {"number":3,"color":"WHITE","from":"g2","to":"g4"},{"number":4,"color":"BLACK","from":"d8","to":"h4"}],
             "createdAt":"2026-12-26T10:00:00Z","updatedAt":"2026-12-26T10:01:00Z"}""";

    private final HttpClient client = HttpClient.newHttpClient();
    private HistoryHttpServer server;

    @BeforeEach
    void start() {
        server = new HistoryHttpServer(new HistoryUseCase(new InMemoryFinishedGameRepository()), new Gson()).start(0);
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
    void archives_a_game_from_game_service_only_once() throws Exception {
        assertResponse(201, "{\"id\":\"g1\",\"whitePlayer\":{\"id\":\"a\",\"name\":\"Ana\"}", post(FINISHED_GAME));
        assertResponse(200, "\"result\":{\"outcome\":\"BLACK_WINS\",\"reason\":\"CHECKMATE\"}", post(FINISHED_GAME));
        assertResponse(200, "\"finishedAt\":\"2026-12-26T10:01:00Z\"", post(FINISHED_GAME.replace("BLACK_WINS", "DRAW")));
        HttpResponse<String> list = get("/api/history/games");
        assertEquals(1, list.body().split("\"id\":\"g1\"").length - 1);
        assertFalse(list.body().contains("board"));
    }

    @Test
    void lists_by_player_and_returns_the_moves_to_replay_a_game() throws Exception {
        post(FINISHED_GAME);
        assertResponse(200, "{\"number\":4,\"color\":\"BLACK\",\"from\":\"d8\",\"to\":\"h4\"}", get("/api/history/games/g1"));
        assertResponse(200, "\"id\":\"g1\"", get("/api/history/games?playerId=b"));
        assertResponse(200, "[]", get("/api/history/games?playerId=nobody"));
        assertResponse(200, "\"startedAt\":\"2026-12-26T10:00:00Z\"", get("/api/history/games?limit=1"));
    }

    @Test
    void reports_errors_as_json() throws Exception {
        assertResponse(404, "{\"status\":404,\"message\":\"Game missing is not in the history.\"}", get("/api/history/games/missing"));
        assertResponse(400, "Only finished games are archived", post(FINISHED_GAME.replace("\"FINISHED\"", "\"IN_PROGRESS\"")));
        assertResponse(400, "\"status\":400", post(FINISHED_GAME.replace("2026-12-26T10:00:00Z", "yesterday")));
        assertResponse(400, "moves is required.", post(FINISHED_GAME.replaceAll("(?s)\"moves\":\\[.*?}\\],", "")));
        assertResponse(400, "A JSON body is required.", post(""));
        assertResponse(400, "\"status\":400", post("{not json"));
        assertResponse(400, "The limit must be between 1 and 100.", get("/api/history/games?limit=500"));
        assertResponse(400, "\"status\":400", get("/api/history/games?limit=many"));
    }

    @Test
    void unexpected_errors_hide_their_details() throws Exception {
        server.stop();
        server = new HistoryHttpServer(new BrokenHistory(), new Gson()).start(0);
        assertResponse(500, "{\"status\":500,\"message\":\"Unexpected error.\"}", get("/api/history/games"));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String body) throws Exception {
        return client.send(HttpRequest.newBuilder(uri("/api/history/games")).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + server.port() + path);
    }

    private static void assertResponse(int status, String fragment, HttpResponse<String> response) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains(fragment), response.body());
    }

    private static class BrokenHistory implements HistoryService {
        @Override
        public boolean archive(FinishedGame game) {
            throw new IllegalStateException("database is down");
        }

        @Override
        public FinishedGame find(String gameId) {
            throw new IllegalStateException("database is down");
        }

        @Override
        public List<FinishedGame> recent(int limit) {
            throw new IllegalStateException("database is down");
        }

        @Override
        public List<FinishedGame> recentOf(String playerId, int limit) {
            throw new IllegalStateException("database is down");
        }
    }
}
