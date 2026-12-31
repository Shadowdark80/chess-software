package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameUpdatedListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameUpdatedObservable {
    private static final System.Logger LOG = System.getLogger(GameUpdatedObservable.class.getName());

    private final List<GameUpdatedListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(GameUpdatedListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(GameUpdatedListener listener) {
        listeners.remove(listener);
    }

    public void notifyGameUpdated(Game game) {
        listeners.forEach(listener -> notifySafely(listener, game));
    }

    private static void notifySafely(GameUpdatedListener listener, Game game) {
        try {
            listener.onGameUpdated(game);
        } catch (RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "A listener failed with game " + game.id() + ": " + error.getMessage());
        }
    }
}
