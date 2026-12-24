package software.ulpgc.chess.room.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.model.RoomStatus;
import software.ulpgc.chess.room.architecture.ports.out.GameDirectoryPort;
import software.ulpgc.chess.room.infrastructure.adapters.persistence.InMemoryRoomRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class RoomUseCaseTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T10:00:00Z"), ZoneOffset.UTC);
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final InMemoryRoomRepository repository = new InMemoryRoomRepository();
    private final List<String> calls = new ArrayList<>();
    private final GameDirectoryPort games = (white, black, token) -> {
        calls.add(white.name() + " vs " + black.name() + " with " + token);
        return "g1";
    };

    private RoomUseCase useCase(GameDirectoryPort directory, String... codes) {
        Iterator<String> next = List.of(codes).iterator();
        return new RoomUseCase(repository, directory, () -> new RoomCode(next.next()), CLOCK);
    }

    private final RoomUseCase rooms = useCase(games, "AAAAA", "BBBBB", "CCCCC");

    @Test
    void opens_a_room_with_a_free_code() {
        repository.insert(Room.createNewRoom(new RoomCode("AAAAA"), bob, CLOCK.instant()));
        Room room = rooms.open(ana);
        assertEquals(new RoomCode("BBBBB"), room.code());
        assertEquals(ana, room.host());
        assertEquals(room, rooms.find("bbbbb"));
    }

    @Test
    void a_host_only_has_one_waiting_room() {
        rooms.open(ana);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> rooms.open(ana));
        assertTrue(error.getMessage().contains("AAAAA"));
    }

    @Test
    void gives_up_if_every_code_is_taken() {
        RoomUseCase unlucky = new RoomUseCase(repository, games, () -> new RoomCode("AAAAA"), CLOCK);
        unlucky.open(ana);
        assertThrows(IllegalStateException.class, () -> unlucky.open(bob));
    }

    @Test
    void joining_creates_the_game_with_the_token_of_the_guest() {
        rooms.open(ana);
        Room room = rooms.join("AAAAA", bob, "bob-token");
        assertEquals(List.of("Ana vs Bob with bob-token"), calls);
        assertEquals(RoomStatus.PLAYING, room.status());
        assertEquals("g1", room.gameId());
        assertEquals(room, rooms.find("AAAAA"));
        assertEquals(List.of(), rooms.waiting());
    }

    @Test
    void a_room_that_could_not_start_its_game_keeps_waiting() {
        RoomUseCase failing = useCase((white, black, token) -> { throw new UncheckedIOException(new IOException("down")); }, "AAAAA");
        Room room = failing.open(ana);
        assertThrows(UncheckedIOException.class, () -> failing.join("AAAAA", bob, "bob-token"));
        assertEquals(room, failing.find("AAAAA"));
    }

    @Test
    void two_guests_cannot_both_take_the_room() {
        Room open = rooms.open(ana);
        repository.claim(open.joinedBy(new Player("c", "Carla")));
        assertThrows(IllegalStateException.class, () -> rooms.join("AAAAA", bob, "bob-token"));
        assertTrue(calls.isEmpty());
    }

    @Test
    void a_late_guest_finds_the_room_taken() {
        Room open = rooms.open(ana);
        InMemoryRoomRepository racing = new InMemoryRoomRepository() {
            @Override
            public boolean claim(Room joined) {
                return false;
            }
        };
        racing.insert(open);
        RoomUseCase late = new RoomUseCase(racing, games, () -> new RoomCode("ZZZZZ"), CLOCK);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> late.join("AAAAA", bob, "t"));
        assertTrue(error.getMessage().contains("just joined"));
    }

    @Test
    void the_host_can_close_a_waiting_room() {
        rooms.open(ana);
        assertThrows(SecurityException.class, () -> rooms.close("AAAAA", bob));
        assertEquals(RoomStatus.CLOSED, rooms.close("AAAAA", ana).status());
        assertEquals(List.of(), rooms.waiting());
        assertEquals("BBBBB", rooms.open(ana).code().value());
    }

    @Test
    void unknown_and_malformed_codes() {
        assertThrows(NoSuchElementException.class, () -> rooms.find("ZZZZZ"));
        assertThrows(IllegalArgumentException.class, () -> rooms.find("nope"));
        assertThrows(NoSuchElementException.class, () -> rooms.join("ZZZZZ", bob, "t"));
    }
}
