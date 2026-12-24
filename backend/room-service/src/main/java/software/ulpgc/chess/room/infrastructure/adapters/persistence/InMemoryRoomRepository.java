package software.ulpgc.chess.room.infrastructure.adapters.persistence;

import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.model.RoomStatus;
import software.ulpgc.chess.room.architecture.ports.out.RoomRepositoryPort;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRoomRepository implements RoomRepositoryPort {
    private final Map<RoomCode, Room> rooms = new ConcurrentHashMap<>();

    @Override
    public void insert(Room room) {
        rooms.put(room.code(), room);
    }

    @Override
    public void update(Room room) {
        rooms.put(room.code(), room);
    }

    @Override
    public boolean claim(Room joined) {
        Room current = rooms.get(joined.code());
        return current != null && current.status() == RoomStatus.WAITING && rooms.replace(joined.code(), current, joined);
    }

    @Override
    public Optional<Room> findByCode(RoomCode code) {
        return Optional.ofNullable(rooms.get(code));
    }

    @Override
    public Optional<Room> findWaitingByHost(String hostId) {
        return findWaiting().stream().filter(room -> room.host().id().equals(hostId)).findFirst();
    }

    @Override
    public List<Room> findWaiting() {
        return rooms.values().stream()
                .filter(room -> room.status() == RoomStatus.WAITING)
                .sorted(Comparator.comparing(Room::createdAt).reversed())
                .toList();
    }
}
