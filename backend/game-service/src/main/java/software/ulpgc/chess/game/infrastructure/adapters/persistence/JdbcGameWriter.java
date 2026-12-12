package software.ulpgc.chess.game.infrastructure.adapters.persistence;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

class JdbcGameWriter {
    private static final String DELETE = "DELETE FROM games WHERE id = ?";
    private static final String INSERT_GAME = "INSERT INTO games (id, white_id, white_name, black_id, black_name, status, "
            + "outcome, end_reason, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERT_MOVE = "INSERT INTO moves (game_id, ply, from_square, to_square) VALUES (?, ?, ?, ?)";

    void write(Connection connection, Game game) throws SQLException {
        execute(connection, DELETE, game.id());
        execute(connection, INSERT_GAME, game.id(), game.whitePlayer().id(), game.whitePlayer().name(),
                game.blackPlayer().id(), game.blackPlayer().name(), game.status().name(),
                game.finalResult().map(result -> result.outcome().name()).orElse(null),
                game.finalResult().map(GameResult::reason).map(Enum::name).orElse(null),
                timestamp(game.createdAt()), timestamp(game.updatedAt()));
        writeMoves(connection, game.id(), game.moves());
    }

    private void writeMoves(Connection connection, String gameId, List<Move> moves) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_MOVE)) {
            for (int ply = 0; ply < moves.size(); ply++) {
                bind(statement, gameId, ply + 1, moves.get(ply).from().toString(), moves.get(ply).to().toString());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void execute(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int index = 0; index < values.length; index++) statement.setObject(index + 1, values[index]);
    }

    private OffsetDateTime timestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
