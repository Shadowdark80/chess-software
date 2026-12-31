package software.ulpgc.chess.game.architecture.ports.out;

import software.ulpgc.chess.game.architecture.model.Game;

@FunctionalInterface
public interface GameUpdatedListener {
    void onGameUpdated(Game game);
}
