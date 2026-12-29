package software.ulpgc.chess.game.architecture.ports.out;

import software.ulpgc.chess.game.architecture.model.Game;

@FunctionalInterface
public interface GameFinishedListener {
    void onGameFinished(Game finishedGame);
}
