package software.ulpgc.chess.room.architecture.ports.out;

import software.ulpgc.chess.room.architecture.model.Player;

@FunctionalInterface
public interface GameDirectoryPort {
    String createGame(Player white, Player black, String playerToken);
}
