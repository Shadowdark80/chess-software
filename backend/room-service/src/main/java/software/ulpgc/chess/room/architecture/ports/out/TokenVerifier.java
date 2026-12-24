package software.ulpgc.chess.room.architecture.ports.out;

import software.ulpgc.chess.room.architecture.model.Player;

import java.util.Optional;

@FunctionalInterface
public interface TokenVerifier {
    Optional<Player> playerOf(String token);
}
