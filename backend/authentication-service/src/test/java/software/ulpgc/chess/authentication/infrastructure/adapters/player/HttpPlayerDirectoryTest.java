package software.ulpgc.chess.authentication.infrastructure.adapters.player;

import com.google.gson.Gson;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.authentication.architecture.model.Player;

import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HttpPlayerDirectoryTest {
    private static final UUID ID = UUID.randomUUID();
    private Javalin fake;

    @AfterEach
    void stop() {
        if (fake != null) fake.stop();
    }

    private HttpPlayerDirectory directoryAnswering(int status, String body) {
        fake = Javalin.create(config -> config.showJavalinBanner = false)
                .post("/api/players", ctx -> ctx.status(status).result(body.replace("{username}", ctx.body())))
                .start(0);
        return new HttpPlayerDirectory("http://localhost:" + fake.port(), HttpClient.newHttpClient(), new Gson());
    }

    @Test
    void creates_the_player_in_player_service() {
        HttpPlayerDirectory directory = directoryAnswering(201, "{\"id\":\"" + ID + "\",\"username\":\"Ana\",\"createdAt\":\"x\"}");
        assertEquals(new Player(ID, "Ana"), directory.create("Ana"));
    }

    @Test
    void translates_the_answers_of_player_service() {
        IllegalStateException taken = assertThrows(IllegalStateException.class,
                () -> directoryAnswering(409, "{\"status\":409,\"message\":\"Username 'Ana' is already taken.\"}").create("Ana"));
        assertEquals("Username 'Ana' is already taken.", taken.getMessage());
        stop();
        assertThrows(IllegalArgumentException.class, () -> directoryAnswering(400, "{\"status\":400,\"message\":\"Invalid username\"}").create("a b"));
        stop();
        UncheckedIOException broken = assertThrows(UncheckedIOException.class, () -> directoryAnswering(500, "boom").create("Ana"));
        assertTrue(broken.getMessage().contains("500: boom"));
    }

    @Test
    void reports_a_player_service_that_is_down() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        HttpPlayerDirectory directory = new HttpPlayerDirectory("http://localhost:" + port, HttpClient.newHttpClient(), new Gson());
        UncheckedIOException error = assertThrows(UncheckedIOException.class, () -> directory.create("Ana"));
        assertEquals("player-service is not available.", error.getMessage());
    }
}
