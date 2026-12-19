package software.ulpgc.chess.authentication.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.authentication.architecture.domain.AuthenticationUseCase;
import software.ulpgc.chess.authentication.architecture.model.Player;
import software.ulpgc.chess.authentication.infrastructure.adapters.persistence.InMemoryCredentialRepository;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.JwtTokenIssuer;
import software.ulpgc.chess.authentication.infrastructure.adapters.security.Pbkdf2PasswordHasher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationHttpServerTest {
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final String ANA = "{\"username\":\"Ana\",\"password\":\"correct-horse\"}";
    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private AuthenticationHttpServer server;

    @BeforeEach
    void start() {
        AuthenticationUseCase auth = new AuthenticationUseCase(new InMemoryCredentialRepository(), this::playerService,
                new Pbkdf2PasswordHasher(1_000),
                new JwtTokenIssuer("a-test-secret-that-is-long-enough-for-hs256", Duration.ofMinutes(30), Clock.systemUTC()),
                Clock.systemUTC());
        server = new AuthenticationHttpServer(auth, gson).start(0);
    }

    private Player playerService(String username) {
        if (username.equals("Offline")) throw new UncheckedIOException(new IOException("player-service is not available."));
        return new Player(ID, username);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void health_check_answers_up() throws Exception {
        assertResponse(200, "UP", get("/health", null));
    }

    @Test
    void registers_and_returns_a_token_and_the_player() throws Exception {
        HttpResponse<String> response = post("/api/auth/register", ANA);
        assertResponse(201, "\"player\":{\"id\":\"" + ID + "\",\"username\":\"Ana\"}", response);
        assertFalse(response.body().contains("correct-horse"));
        assertFalse(response.body().contains("pbkdf2"));
    }

    @Test
    void logs_in_and_identifies_the_player_with_the_token() throws Exception {
        post("/api/auth/register", ANA);
        String token = json(post("/api/auth/login", ANA)).get("token").getAsString();
        assertResponse(200, "{\"playerId\":\"" + ID + "\",\"username\":\"Ana\"}", get("/api/auth/me", "Bearer " + token));
    }

    @Test
    void bad_requests() throws Exception {
        assertResponse(400, "password is required", post("/api/auth/register", "{\"username\":\"Ana\"}"));
        assertResponse(400, "username is required", post("/api/auth/login", "{\"password\":\"x\"}"));
        assertResponse(400, "between 8 and 64", post("/api/auth/register", "{\"username\":\"Ana\",\"password\":\"short\"}"));
        assertResponse(400, "Invalid username", post("/api/auth/register", "{\"username\":\"a b\",\"password\":\"correct-horse\"}"));
        assertResponse(400, "Request body is required", post("/api/auth/register", ""));
        assertResponse(400, "\"status\":400", post("/api/auth/login", "{oops"));
    }

    @Test
    void unauthorized() throws Exception {
        post("/api/auth/register", ANA);
        assertResponse(401, "Invalid username or password", post("/api/auth/login", "{\"username\":\"Ana\",\"password\":\"wrong-horse\"}"));
        assertResponse(401, "Invalid username or password", post("/api/auth/login", "{\"username\":\"Nobody\",\"password\":\"correct-horse\"}"));
        assertResponse(401, "Missing header", get("/api/auth/me", null));
        assertResponse(401, "Missing header", get("/api/auth/me", "Basic abc"));
        assertResponse(401, "Invalid or expired token", get("/api/auth/me", "Bearer a.b.c"));
    }

    @Test
    void duplicated_usernames_are_a_conflict() throws Exception {
        post("/api/auth/register", ANA);
        assertResponse(409, "already taken", post("/api/auth/register", ANA.replace("Ana", "ANA")));
    }

    @Test
    void an_unreachable_player_service_is_a_bad_gateway() throws Exception {
        assertResponse(502, "player-service is not available", post("/api/auth/register", "{\"username\":\"Offline\",\"password\":\"correct-horse\"}"));
    }

    @Test
    void unexpected_errors_are_internal_server_errors() {
        assertEquals(500, ErrorHandler.statusOf(new RuntimeException("boom")));
    }

    private HttpResponse<String> get(String path, String authorization) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).GET();
        if (authorization != null) request.header("Authorization", authorization);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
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
