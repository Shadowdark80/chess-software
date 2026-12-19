package software.ulpgc.chess.game.architecture.ports.out;

import java.util.Optional;

@FunctionalInterface
public interface TokenVerifier {
    Optional<String> playerIdOf(String token);
}
