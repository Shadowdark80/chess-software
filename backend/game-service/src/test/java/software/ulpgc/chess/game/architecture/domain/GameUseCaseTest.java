package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.GameStatus;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;
import software.ulpgc.chess.game.infrastructure.adapters.persistence.InMemoryGameRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GameUseCaseTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC);
    private final InMemoryGameRepository repository = new InMemoryGameRepository();
    private final List<Game> published = new ArrayList<>();
    private final GameUseCase games = new GameUseCase(repository, published::add, () -> "g1", CLOCK);
    private final Game created = games.create("w", new Player("w", "White"), new Player("b", "Black"));

    @Test
    void creates_and_stores_a_game_in_progress() {
        assertEquals("g1", created.id());
        assertEquals(GameStatus.IN_PROGRESS, created.status());
        assertEquals(CLOCK.instant(), created.createdAt());
        assertEquals(Optional.of(created), repository.findById("g1"));
        assertEquals(created, games.get("g1"));
    }

    @Test
    void only_one_of_the_players_can_create_or_resign_a_game() {
        GameUseCase others = new GameUseCase(repository, published::add, () -> "g2", CLOCK);
        assertThrows(SecurityException.class, () -> others.create("stranger", created.whitePlayer(), created.blackPlayer()));
        assertEquals(Optional.empty(), repository.findById("g2"));
        assertEquals("g2", others.create("b", created.whitePlayer(), created.blackPlayer()).id());
        assertThrows(SecurityException.class, () -> games.resign("g1", "stranger"));
        assertTrue(published.isEmpty());
    }

    @Test
    void unknown_games_are_not_found() {
        assertThrows(NoSuchElementException.class, () -> games.get("missing"));
        assertThrows(NoSuchElementException.class, () -> games.move("missing", "w", Move.fromTo("e2", "e4")));
        assertThrows(NoSuchElementException.class, () -> games.resign("missing", "w"));
    }

    @Test
    void registers_valid_moves_and_persists_them() {
        Game played = games.move("g1", "w", Move.fromTo("e2", "e4"));
        assertEquals(List.of(Move.fromTo("e2", "e4")), played.moves());
        assertEquals(PieceColor.BLACK, played.turn());
        assertEquals(played, games.get("g1"));
        assertTrue(published.isEmpty());
    }

    @Test
    void rejects_moves_out_of_turn_or_from_strangers() {
        assertThrows(IllegalStateException.class, () -> games.move("g1", "b", Move.fromTo("e7", "e5")));
        assertThrows(SecurityException.class, () -> games.move("g1", "stranger", Move.fromTo("e2", "e4")));
        assertThrows(NullPointerException.class, () -> games.move("g1", null, Move.fromTo("e2", "e4")));
    }

    @Test
    void rejects_invalid_moves_without_changing_the_game() {
        assertThrows(IllegalArgumentException.class, () -> games.move("g1", "w", Move.fromTo("e2", "e5")));
        assertEquals(created, games.get("g1"));
    }

    @Test
    void checkmate_finishes_the_game_and_publishes_it_once() {
        play(Move.fromTo("f2", "f3"), Move.fromTo("e7", "e5"), Move.fromTo("g2", "g4"));
        Game mated = games.move("g1", "b", Move.fromTo("d8", "h4"));
        assertEquals(Optional.of(GameResult.checkmate(PieceColor.BLACK)), mated.finalResult());
        assertEquals(List.of(mated), published);
        assertThrows(IllegalStateException.class, () -> games.move("g1", "w", Move.fromTo("a2", "a3")));
    }

    @Test
    void resigning_gives_the_win_to_the_opponent() {
        Game resigned = games.resign("g1", "w");
        assertEquals(Optional.of(GameResult.resignation(PieceColor.BLACK)), resigned.finalResult());
        assertEquals(List.of(resigned), published);
        assertThrows(IllegalStateException.class, () -> games.resign("g1", "b"));
        assertEquals(1, published.size());
    }

    private void play(Move... moves) {
        for (Move move : moves) games.move("g1", games.get("g1").turn() == PieceColor.WHITE ? "w" : "b", move);
    }
}
