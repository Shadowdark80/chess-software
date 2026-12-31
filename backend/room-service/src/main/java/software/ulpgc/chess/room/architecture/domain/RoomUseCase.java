package software.ulpgc.chess.room.architecture.domain;

import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.ports.in.RoomService;
import software.ulpgc.chess.room.architecture.ports.out.GameDirectoryPort;
import software.ulpgc.chess.room.architecture.ports.out.RoomCodeGenerator;
import software.ulpgc.chess.room.architecture.ports.out.RoomRepositoryPort;

import java.time.Clock;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Stream;

public class RoomUseCase implements RoomService {
    private static final int CODE_ATTEMPTS = 20;

    private final RoomRepositoryPort rooms;
    private final GameDirectoryPort games;
    private final RoomCodeGenerator codes;
    private final Clock clock;
    private final RoomUpdatedObservable roomUpdated;

    public RoomUseCase(RoomRepositoryPort rooms, GameDirectoryPort games, RoomCodeGenerator codes, Clock clock) {
        this(rooms, games, codes, clock, new RoomUpdatedObservable());
    }

    public RoomUseCase(RoomRepositoryPort rooms, GameDirectoryPort games, RoomCodeGenerator codes, Clock clock, RoomUpdatedObservable roomUpdated) {
        this.rooms = rooms;
        this.games = games;
        this.codes = codes;
        this.clock = clock;
        this.roomUpdated = roomUpdated;
    }

    @Override
    public Room open(Player host) {
        rooms.findWaitingByHost(host.id()).ifPresent(open -> {
            throw new IllegalStateException("You already have room " + open.code() + " waiting for a rival.");
        });
        Room room = Room.createNewRoom(freeCode(), host, clock.instant());
        rooms.insert(room);
        return room;
    }

    @Override
    public Room join(String code, Player guest, String guestToken) {
        Room waiting = find(code);
        Room joined = waiting.joinedBy(guest);
        if (!rooms.claim(joined)) throw new IllegalStateException("Somebody else has just joined room " + waiting.code() + ".");
        return startGame(waiting, joined, guestToken);
    }

    @Override
    public Room close(String code, Player host) {
        Room closed = find(code).closedBy(host);
        rooms.update(closed);
        roomUpdated.notifyRoomUpdated(closed);
        return closed;
    }

    @Override
    public Room find(String code) {
        RoomCode roomCode = new RoomCode(code);
        return rooms.findByCode(roomCode).orElseThrow(() -> new NoSuchElementException("Room " + roomCode + " does not exist."));
    }

    @Override
    public List<Room> waiting() {
        return rooms.findWaiting();
    }

    private Room startGame(Room waiting, Room joined, String guestToken) {
        try {
            Room playing = joined.playing(games.createGame(joined.host(), joined.guest(), guestToken));
            rooms.update(playing);
            roomUpdated.notifyRoomUpdated(playing);
            return playing;
        } catch (RuntimeException gameNotCreated) {
            rooms.update(waiting);
            throw gameNotCreated;
        }
    }

    private RoomCode freeCode() {
        return Stream.generate(codes::next).limit(CODE_ATTEMPTS)
                .filter(candidate -> rooms.findByCode(candidate).isEmpty())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not find a free room code, try again."));
    }
}
