package software.ulpgc.chess.game.architecture.ports.out;

import software.ulpgc.chess.game.architecture.model.Game;

@FunctionalInterface
public interface GameFinishedPublisher {
    void publish(Game finishedGame);
}
