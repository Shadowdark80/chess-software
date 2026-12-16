package software.ulpgc.chess.player.architecture.ports.out;

import software.ulpgc.chess.player.architecture.model.Player;

import java.util.Optional;
import java.util.UUID;

public interface PlayerRepositoryPort {
    void save(Player player);

    Optional<Player> findById(UUID playerId);

    Optional<Player> findByUsername(String username);
}
