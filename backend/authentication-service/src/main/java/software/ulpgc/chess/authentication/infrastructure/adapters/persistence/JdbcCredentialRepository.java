package software.ulpgc.chess.authentication.infrastructure.adapters.persistence;

import software.ulpgc.chess.authentication.architecture.model.Credential;
import software.ulpgc.chess.authentication.architecture.ports.out.CredentialRepositoryPort;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

public class JdbcCredentialRepository implements CredentialRepositoryPort {
    private static final String INSERT = "INSERT INTO credentials (player_id, username, username_lower, password_hash, created_at) "
            + "VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT = "SELECT player_id, username, password_hash, created_at FROM credentials WHERE username_lower = ?";

    private final Database database;

    public JdbcCredentialRepository(Database database) {
        this.database = database;
        SchemaMigration.apply(database);
    }

    @Override
    public void save(Credential credential) {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
                statement.setObject(1, credential.playerId());
                statement.setString(2, credential.username());
                statement.setString(3, Credential.normalize(credential.username()));
                statement.setString(4, credential.passwordHash());
                statement.setObject(5, credential.createdAt().atOffset(ZoneOffset.UTC));
                return statement.executeUpdate();
            }
        });
    }

    @Override
    public Optional<Credential> findByUsername(String username) {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(SELECT)) {
                statement.setString(1, Credential.normalize(username));
                ResultSet row = statement.executeQuery();
                return row.next() ? Optional.of(toCredential(row)) : Optional.empty();
            }
        });
    }

    private Credential toCredential(ResultSet row) throws SQLException {
        return new Credential(row.getObject("player_id", UUID.class), row.getString("username"),
                row.getString("password_hash"), row.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
