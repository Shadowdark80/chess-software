package software.ulpgc.chess.player.infrastructure.adapters.persistence;

import software.ulpgc.chess.player.architecture.model.Player;
import software.ulpgc.chess.player.architecture.ports.out.PlayerRepositoryPort;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryPlayerRepository implements PlayerRepositoryPort {
    private final Map<UUID, Player> players = new ConcurrentHashMap<>();

    @Override
    public void save(Player player) {
        players.put(player.id(), player);
    }

    @Override
    public Optional<Player> findById(UUID playerId) {
        return Optional.ofNullable(players.get(playerId));
    }

    @Override
    public Optional<Player> findByUsername(String username) {
        return players.values().stream()
                .filter(player -> player.normalizedUsername().equals(Player.normalize(username)))
                .findFirst();
    }
}
