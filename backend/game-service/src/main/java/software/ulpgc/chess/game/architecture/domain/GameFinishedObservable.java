package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameFinishedListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameFinishedObservable {
    private static final System.Logger LOG = System.getLogger(GameFinishedObservable.class.getName());

    private final List<GameFinishedListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(GameFinishedListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(GameFinishedListener listener) {
        listeners.remove(listener);
    }

    public void notifyGameFinished(Game finishedGame) {
        listeners.forEach(listener -> notifySafely(listener, finishedGame));
    }

    private static void notifySafely(GameFinishedListener listener, Game finishedGame) {
        try {
            listener.onGameFinished(finishedGame);
        } catch (RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "A listener failed with game " + finishedGame.id() + ": " + error.getMessage());
        }
    }
}
