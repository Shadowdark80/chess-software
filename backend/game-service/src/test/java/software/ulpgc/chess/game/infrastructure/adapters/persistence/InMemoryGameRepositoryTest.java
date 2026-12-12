package software.ulpgc.chess.game.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.Player;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryGameRepositoryTest {
    private final InMemoryGameRepository repository = new InMemoryGameRepository();

    @Test
    void saves_and_finds_games() {
        Game game = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), Instant.now());
        repository.save(game);
        assertEquals(Optional.of(game), repository.findById("g1"));
        assertEquals(Optional.empty(), repository.findById("other"));
        assertEquals(Optional.empty(), repository.findById(null));
    }
}
