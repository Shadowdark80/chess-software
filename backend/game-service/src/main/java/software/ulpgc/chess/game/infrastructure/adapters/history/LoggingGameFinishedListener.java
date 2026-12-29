package software.ulpgc.chess.game.infrastructure.adapters.history;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedListener;

public class LoggingGameFinishedListener implements GameFinishedListener {
    private static final System.Logger LOG = System.getLogger(LoggingGameFinishedListener.class.getName());

    @Override
    public void onGameFinished(Game finishedGame) {
        LOG.log(System.Logger.Level.INFO, "Game " + finishedGame.id() + " finished: " + finishedGame.result());
    }
}
