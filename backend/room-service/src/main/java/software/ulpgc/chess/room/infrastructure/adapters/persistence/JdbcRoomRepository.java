package software.ulpgc.chess.room.infrastructure.adapters.persistence;

import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;
import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.model.RoomStatus;
import software.ulpgc.chess.room.architecture.ports.out.RoomRepositoryPort;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRoomRepository implements RoomRepositoryPort {
    private static final String INSERT = "INSERT INTO rooms (host_id, host_name, guest_id, guest_name, status, game_id, created_at, code) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE = "UPDATE rooms SET host_id = ?, host_name = ?, guest_id = ?, guest_name = ?, status = ?, "
            + "game_id = ?, created_at = ? WHERE code = ?";
    private static final String SELECT = "SELECT * FROM rooms WHERE ";
    private static final int WAITING_LIMIT = 50;

    private final Database database;

    public JdbcRoomRepository(Database database) {
        this.database = database;
        SchemaMigration.apply(database);
    }

    @Override
    public void insert(Room room) {
        write(INSERT, room);
    }

    @Override
    public void update(Room room) {
        write(UPDATE, room);
    }

    @Override
    public boolean claim(Room joined) {
        return write(UPDATE + " AND status = 'WAITING'", joined) == 1;
    }

    @Override
    public Optional<Room> findByCode(RoomCode code) {
        return select("code = ?", code.value()).stream().findFirst();
    }

    @Override
    public Optional<Room> findWaitingByHost(String hostId) {
        return select("status = 'WAITING' AND host_id = ?", hostId).stream().findFirst();
    }

    @Override
    public List<Room> findWaiting() {
        return select("status = 'WAITING' ORDER BY created_at DESC LIMIT " + WAITING_LIMIT);
    }

    private int write(String sql, Room room) {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, room.host().id(), room.host().name(), room.rival().map(Player::id).orElse(null),
                        room.rival().map(Player::name).orElse(null), room.status().name(), room.game().orElse(null),
                        room.createdAt().atOffset(ZoneOffset.UTC), room.code().value());
                return statement.executeUpdate();
            }
        });
    }

    private List<Room> select(String condition, Object... values) {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(SELECT + condition)) {
                bind(statement, values);
                return readAll(statement.executeQuery());
            }
        });
    }

    private void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int index = 0; index < values.length; index++) statement.setObject(index + 1, values[index]);
    }

    private List<Room> readAll(ResultSet rows) throws SQLException {
        List<Room> rooms = new ArrayList<>();
        while (rows.next()) rooms.add(toRoom(rows));
        return rooms;
    }

    private Room toRoom(ResultSet row) throws SQLException {
        return new Room(new RoomCode(row.getString("code")), new Player(row.getString("host_id"), row.getString("host_name")),
                guestOf(row), RoomStatus.valueOf(row.getString("status")), row.getString("game_id"),
                row.getObject("created_at", OffsetDateTime.class).toInstant());
    }

    private Player guestOf(ResultSet row) throws SQLException {
        String id = row.getString("guest_id");
        return id == null ? null : new Player(id, row.getString("guest_name"));
    }
}
