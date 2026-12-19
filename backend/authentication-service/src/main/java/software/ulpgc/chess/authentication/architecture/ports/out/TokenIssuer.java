package software.ulpgc.chess.authentication.architecture.ports.out;

import software.ulpgc.chess.authentication.architecture.model.Player;

import java.util.Optional;

public interface TokenIssuer {
    String issue(Player player);

    Optional<Player> verify(String token);
}
