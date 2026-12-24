package software.ulpgc.chess.room.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private final Player ana = new Player("a", "Ana");
    private final Player bob = new Player("b", "Bob");
    private final Room room = Room.createNewRoom(new RoomCode("ABC23"), ana, NOW);

    @Test
    void room_codes_use_five_unambiguous_characters() {
        assertEquals("ABC23", new RoomCode(" abc23 ").value());
        assertEquals("ABC23", new RoomCode("ABC23").toString());
        assertThrows(IllegalArgumentException.class, () -> new RoomCode("ABCD"));
        assertThrows(IllegalArgumentException.class, () -> new RoomCode("ABCDEF"));
        assertThrows(IllegalArgumentException.class, () -> new RoomCode("ABCD0"));
        assertThrows(IllegalArgumentException.class, () -> new RoomCode("ABCDI"));
        assertThrows(NullPointerException.class, () -> new RoomCode(null));
    }

    @Test
    void a_new_room_waits_for_a_rival() {
        assertEquals(RoomStatus.WAITING, room.status());
        assertEquals(Optional.empty(), room.rival());
        assertEquals(Optional.empty(), room.game());
        assertTrue(room.isHost(ana));
        assertFalse(room.isHost(bob));
    }

    @Test
    void a_rival_joins_and_the_game_starts() {
        Room joined = room.joinedBy(bob);
        assertEquals(RoomStatus.PLAYING, joined.status());
        assertEquals(Optional.of(bob), joined.rival());
        assertEquals(Optional.of("g1"), joined.playing("g1").game());
    }

    @Test
    void nobody_can_join_their_own_room_or_a_room_in_use() {
        assertThrows(IllegalStateException.class, () -> room.joinedBy(ana));
        Room joined = room.joinedBy(bob);
        assertThrows(IllegalStateException.class, () -> joined.joinedBy(new Player("c", "Carla")));
        assertThrows(IllegalStateException.class, () -> joined.closedBy(ana));
    }

    @Test
    void only_the_host_can_close_a_waiting_room() {
        assertThrows(SecurityException.class, () -> room.closedBy(bob));
        Room closed = room.closedBy(ana);
        assertEquals(RoomStatus.CLOSED, closed.status());
        assertThrows(IllegalStateException.class, () -> closed.joinedBy(bob));
    }

    @Test
    void requires_its_data() {
        RoomCode code = new RoomCode("ABC23");
        assertThrows(NullPointerException.class, () -> new Room(null, ana, null, RoomStatus.WAITING, null, NOW));
        assertThrows(NullPointerException.class, () -> new Room(code, null, null, RoomStatus.WAITING, null, NOW));
        assertThrows(NullPointerException.class, () -> new Room(code, ana, null, null, null, NOW));
        assertThrows(NullPointerException.class, () -> new Room(code, ana, null, RoomStatus.WAITING, null, null));
        assertThrows(NullPointerException.class, () -> new Player(null, "Ana"));
        assertThrows(NullPointerException.class, () -> new Player("a", null));
        assertThrows(NullPointerException.class, () -> room.joinedBy(bob).playing(null));
    }
}
