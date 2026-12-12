package software.ulpgc.chess.game.infrastructure.adapters.persistence;

import software.ulpgc.chess.game.architecture.model.BoardFactory;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class JdbcGameReader {
    private static final String SELECT_GAME = "SELECT * FROM games WHERE id = ?";
    private static final String SELECT_MOVES = "SELECT from_square, to_square FROM moves WHERE game_id = ? ORDER BY ply";

    Optional<Game> read(Connection connection, String gameId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_GAME)) {
            statement.setString(1, gameId);
            ResultSet row = statement.executeQuery();
            return row.next() ? Optional.of(toGame(row, readMoves(connection, gameId))) : Optional.empty();
        }
    }

    private List<Move> readMoves(Connection connection, String gameId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_MOVES)) {
            statement.setString(1, gameId);
            ResultSet rows = statement.executeQuery();
            List<Move> moves = new ArrayList<>();
            while (rows.next()) moves.add(Move.fromTo(rows.getString("from_square"), rows.getString("to_square")));
            return moves;
        }
    }

    private Game toGame(ResultSet row, List<Move> moves) throws SQLException {
        return new Game(row.getString("id"),
                new Player(row.getString("white_id"), row.getString("white_name")),
                new Player(row.getString("black_id"), row.getString("black_name")),
                moves, BoardFactory.createStandardBoard().applyAll(moves), resultOf(row),
                instant(row, "created_at"), instant(row, "updated_at"));
    }

    private GameResult resultOf(ResultSet row) throws SQLException {
        String reason = row.getString("end_reason");
        return reason == null ? null
                : new GameResult(GameResult.Outcome.valueOf(row.getString("outcome")), GameResult.EndReason.valueOf(reason));
    }

    private Instant instant(ResultSet row, String column) throws SQLException {
        return row.getObject(column, OffsetDateTime.class).toInstant();
    }
}
