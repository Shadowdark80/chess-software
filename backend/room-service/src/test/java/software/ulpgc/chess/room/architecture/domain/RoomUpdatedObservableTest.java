package software.ulpgc.chess.room.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.model.RoomStatus;
import software.ulpgc.chess.room.architecture.ports.out.RoomUpdatedListener;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.InMemoryRoomRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomUpdatedObservableTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final Iterator<String> codes = List.of("AAAAA", "BBBBB").iterator();
    private final RoomUpdatedObservable roomUpdated = new RoomUpdatedObservable();
    private final RoomUseCase rooms = new RoomUseCase(new InMemoryRoomRepository(), (white, black, token) -> "g1",
            () -> new RoomCode(codes.next()), CLOCK, roomUpdated);
    private final List<Room> updated = new ArrayList<>();

    @Test
    void the_listeners_hear_when_the_game_starts_and_when_a_room_closes_but_not_when_it_opens() {
        roomUpdated.subscribe(updated::add);

        Room playing = rooms.join(rooms.open(ana).code().value(), bob, "token");
        Room closed = rooms.close(rooms.open(ana).code().value(), ana);

        assertEquals(List.of(playing, closed), updated);
        assertEquals(List.of(RoomStatus.PLAYING, RoomStatus.CLOSED), updated.stream().map(Room::status).toList());
    }

    @Test
    void a_failing_or_unsubscribed_listener_does_not_stop_the_game_from_starting() {
        RoomUpdatedListener broken = room -> {
            throw new IllegalStateException("realtime-service is down");
        };
        RoomUpdatedListener leaving = updated::add;
        roomUpdated.subscribe(broken);
        roomUpdated.subscribe(leaving);
        roomUpdated.unsubscribe(leaving);

        assertEquals(RoomStatus.PLAYING, rooms.join(rooms.open(ana).code().value(), bob, "token").status());
        assertTrue(updated.isEmpty());
    }
}
