package software.ulpgc.chess.player.architecture.domain;

import software.ulpgc.chess.player.architecture.model.Player;
import software.ulpgc.chess.player.architecture.ports.in.PlayerService;
import software.ulpgc.chess.player.architecture.ports.out.PlayerRepositoryPort;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

public class PlayerUseCase implements PlayerService {
    private final PlayerRepositoryPort repository;
    private final Supplier<UUID> idGenerator;
    private final Clock clock;

    public PlayerUseCase(PlayerRepositoryPort repository, Supplier<UUID> idGenerator, Clock clock) {
        this.repository = repository;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    @Override
    public Player register(String username) {
        Player player = new Player(idGenerator.get(), username, clock.instant().truncatedTo(ChronoUnit.MICROS));
        requireFreeUserName(player.username());
        repository.save(player);
        return player;
    }

    @Override
    public Player get(String playerId) {
        UUID id = UUID.fromString(Objects.requireNonNull(playerId, "Player id is required."));
        return repository.findById(id).orElseThrow(() -> new NoSuchElementException("Player " + playerId + " does not exist."));
    }

    @Override
    public Player findByUsername(String username) {
        Objects.requireNonNull(username, "username is required.");
        return repository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Player '" + username + "' does not exist."));
    }

    private void requireFreeUserName(String username) {
        repository.findByUsername(username).ifPresent(taken -> {
            throw new IllegalStateException("Username '" + taken.username() + "' is already taken.");
        });
    }
}
