package software.ulpgc.chess.authentication.architecture.ports.out;

import software.ulpgc.chess.authentication.architecture.model.Player;

@FunctionalInterface
public interface PlayerDirectoryPort {

    Player create(String username);
}
