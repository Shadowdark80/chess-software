package software.ulpgc.chess.room.architecture.ports.out;

import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;

import java.util.List;
import java.util.Optional;

public interface RoomRepositoryPort {
    void insert(Room room);

    void update(Room room);

    boolean claim(Room joined);

    Optional<Room> findByCode(RoomCode code);

    Optional<Room> findWaitingByHost(String hostId);

    List<Room> findWaiting();
}
