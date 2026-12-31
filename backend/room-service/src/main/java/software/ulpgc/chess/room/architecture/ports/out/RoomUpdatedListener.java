package software.ulpgc.chess.room.architecture.ports.out;

import software.ulpgc.chess.room.architecture.model.Room;

@FunctionalInterface
public interface RoomUpdatedListener {
    void onRoomUpdated(Room room);
}
