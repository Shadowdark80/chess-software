package software.ulpgc.chess.room.architecture.domain;

import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.ports.out.RoomUpdatedListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RoomUpdatedObservable {
    private static final System.Logger LOG = System.getLogger(RoomUpdatedObservable.class.getName());

    private final List<RoomUpdatedListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(RoomUpdatedListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(RoomUpdatedListener listener) {
        listeners.remove(listener);
    }

    public void notifyRoomUpdated(Room room) {
        listeners.forEach(listener -> notifySafely(listener, room));
    }

    private static void notifySafely(RoomUpdatedListener listener, Room room) {
        try {
            listener.onRoomUpdated(room);
        } catch (RuntimeException error) {
            LOG.log(System.Logger.Level.WARNING, "A listener failed with room " + room.code() + ": " + error.getMessage());
        }
    }
}
