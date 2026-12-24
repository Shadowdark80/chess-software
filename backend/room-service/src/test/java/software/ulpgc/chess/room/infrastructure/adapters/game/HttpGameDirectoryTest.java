package software.ulpgc.chess.room.infrastructure.adapters.game;

import com.google.gson.Gson;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;

import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HttpGameDirectoryTest {
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final List<String> received = new ArrayList<>();
    private Javalin fake;

    @AfterEach
    void stop() {
        if (fake != null) fake.stop();
    }

    private HttpGameDirectory gameServiceAnswering(int status, String body) {
        fake = Javalin.create(config -> config.showJavalinBanner = false)
                .post("/api/games", ctx -> {
                    received.add(ctx.header("Authorization") + " " + ctx.body());
                    ctx.status(status).result(body);
                })
                .start(0);
        return new HttpGameDirectory("http://localhost:" + fake.port(), HttpClient.newHttpClient(), new Gson());
    }

    @Test
    void creates_the_game_on_behalf_of_the_player() {
        String id = gameServiceAnswering(201, "{\"id\":\"g1\",\"status\":\"IN_PROGRESS\"}").createGame(ana, bob, "bob-token");
        assertEquals("g1", id);
        assertEquals(1, received.size());
        assertTrue(received.getFirst().startsWith("Bearer bob-token "));
        assertTrue(received.getFirst().contains("\"whitePlayer\":{\"id\":\"a\",\"name\":\"Ana\"}"));
        assertTrue(received.getFirst().contains("\"blackPlayer\":{\"id\":\"b\",\"name\":\"Bob\"}"));
    }

    @Test
    void any_other_answer_is_a_failure_of_game_service() {
        UncheckedIOException error = assertThrows(UncheckedIOException.class,
                () -> gameServiceAnswering(403, "{\"status\":403}").createGame(ana, bob, "t"));
        assertTrue(error.getMessage().contains("403"));
    }

    @Test
    void reports_a_game_service_that_is_down() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        HttpGameDirectory directory = new HttpGameDirectory("http://localhost:" + port, HttpClient.newHttpClient(), new Gson());
        assertEquals("game-service is not available.", assertThrows(UncheckedIOException.class, () -> directory.createGame(ana, bob, "t")).getMessage());
    }
}
