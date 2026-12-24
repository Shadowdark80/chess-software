package software.ulpgc.chess.room.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.ports.out.RoomRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RoomRepositoriesTest {
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private final Player ana = new Player("a", "Ana");
    private final Room older = Room.createNewRoom(new RoomCode("AAAAA"), ana, NOW);
    private final Room newer = Room.createNewRoom(new RoomCode("BBBBB"), new Player("b", "Bob"), NOW.plusSeconds(60));
    private final Database database = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");

    @Test
    void in_memory_repository() throws Exception {
        assertStoresRooms(new InMemoryRoomRepository());
        assertOnlyOneGuestWins(new InMemoryRoomRepository());
    }

    @Test
    void jdbc_repository() throws Exception {
        assertStoresRooms(new JdbcRoomRepository(database));
        assertEquals(Optional.of(older.joinedBy(new Player("c", "Carla")).playing("g1")),
                new JdbcRoomRepository(database).findByCode(older.code()));
    }

    @Test
    void jdbc_repository_lets_only_one_guest_in() throws Exception {
        assertOnlyOneGuestWins(new JdbcRoomRepository(database));
    }

    @Test
    void database_failures_are_reported() {
        Database broken = new Database("jdbc:h2:mem:broken;IFEXISTS=TRUE", "sa", "");
        RuntimeException error = assertThrows(RuntimeException.class, () -> new JdbcRoomRepository(broken));
        assertTrue(error.getMessage().startsWith("Database error"));
    }

    private void assertStoresRooms(RoomRepositoryPort rooms) {
        rooms.insert(older);
        rooms.insert(newer);
        assertEquals(List.of(newer, older), rooms.findWaiting());
        assertEquals(Optional.of(older), rooms.findWaitingByHost("a"));
        assertEquals(Optional.empty(), rooms.findByCode(new RoomCode("CCCCC")));
        Room joined = older.joinedBy(new Player("c", "Carla"));
        assertTrue(rooms.claim(joined));
        assertFalse(rooms.claim(older.joinedBy(new Player("d", "Dani"))));
        rooms.update(joined.playing("g1"));
        assertEquals(Optional.of(joined.playing("g1")), rooms.findByCode(older.code()));
        assertEquals(List.of(newer), rooms.findWaiting());
        assertEquals(Optional.empty(), rooms.findWaitingByHost("a"));
    }

    private void assertOnlyOneGuestWins(RoomRepositoryPort rooms) throws Exception {
        rooms.insert(older);
        List<Callable<Boolean>> guests = IntStream.range(0, 8)
                .<Callable<Boolean>>mapToObj(index -> () -> rooms.claim(older.joinedBy(new Player("g" + index, "Guest" + index))))
                .toList();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            long winners = pool.invokeAll(guests).stream().filter(result -> {
                try {
                    return result.get();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).count();
            assertEquals(1, winners);
        }
    }
}
