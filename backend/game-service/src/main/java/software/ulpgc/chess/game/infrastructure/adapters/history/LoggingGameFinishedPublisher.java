package software.ulpgc.chess.game.infrastructure.adapters.history;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedPublisher;

public class LoggingGameFinishedPublisher implements GameFinishedPublisher {
    private static final System.Logger LOG = System.getLogger(LoggingGameFinishedPublisher.class.getName());

    @Override
    public void publish(Game finishedGame) {
        LOG.log(System.Logger.Level.INFO, "Game " + finishedGame.id() + " finished: " + finishedGame.result()
                + " (HISTORY_SERVICE_URL not set, history-service was not notified)");
    }
}
