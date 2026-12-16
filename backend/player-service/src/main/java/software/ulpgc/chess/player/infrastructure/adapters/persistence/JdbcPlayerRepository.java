package software.ulpgc.chess.player.infrastructure.adapters.persistence;

import software.ulpgc.chess.player.architecture.model.Player;
import software.ulpgc.chess.player.architecture.ports.out.PlayerRepositoryPort;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

public class JdbcPlayerRepository implements PlayerRepositoryPort {
    private static final String INSERT = "INSERT INTO players (id, username, username_lower, created_at) VALUES (?, ?, ?, ?)";
    private static final String SELECT = "SELECT id, username, created_at FROM players WHERE ";

    private final Database database;

    public JdbcPlayerRepository(Database database) {
        this.database = database;
        SchemaMigration.apply(database);
    }

    @Override
    public void save(Player player) {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
                statement.setObject(1, player.id());
                statement.setString(2, player.username());
                statement.setString(3, player.normalizedUsername());
                statement.setObject(4, player.createdAt().atOffset(ZoneOffset.UTC));
                return statement.executeUpdate();
            }
        });
    }

    @Override
    public Optional<Player> findById(UUID playerId) {
        return findOne("id = ?", playerId);
    }

    @Override
    public Optional<Player> findByUsername(String username) {
        return findOne("username_lower = ?", Player.normalize(username));
    }

    private Optional<Player> findOne(String condition, Object value) {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(SELECT + condition)) {
                statement.setObject(1, value);
                ResultSet row = statement.executeQuery();
                return row.next() ? Optional.of(toPlayer(row)) : Optional.empty();
            }
        });
    }

    private Player toPlayer(ResultSet row) throws SQLException {
        return new Player(row.getObject("id", UUID.class), row.getString("username"),
                row.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
