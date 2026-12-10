package software.ulpgc.chess.game.architecture.ports.out;

import software.ulpgc.chess.game.architecture.model.Game;

import java.util.Optional;

public interface GameRepositoryPort {
    void save(Game game);
    Optional<Game> findById(String gameId);
}
