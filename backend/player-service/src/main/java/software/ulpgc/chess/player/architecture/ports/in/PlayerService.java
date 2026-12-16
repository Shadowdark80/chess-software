package software.ulpgc.chess.player.architecture.ports.in;

import software.ulpgc.chess.player.architecture.model.Player;

public interface PlayerService {
    Player register(String username);

    Player get(String playerId);

    Player findByUsername(String username);
}
