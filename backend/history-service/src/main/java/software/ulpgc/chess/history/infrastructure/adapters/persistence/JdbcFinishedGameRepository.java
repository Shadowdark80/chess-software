package software.ulpgc.chess.history.infrastructure.adapters.persistence;

import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.model.GameResult;
import software.ulpgc.chess.history.architecture.model.Move;
import software.ulpgc.chess.history.architecture.model.Outcome;
import software.ulpgc.chess.history.architecture.model.Player;
import software.ulpgc.chess.history.architecture.ports.out.FinishedGameRepositoryPort;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class JdbcFinishedGameRepository implements FinishedGameRepositoryPort {
    private static final String INSERT_GAME = "INSERT INTO finished_games (id, white_id, white_name, black_id, black_name, outcome, "
            + "reason, started_at, finished_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING";
    private static final String INSERT_MOVE = "INSERT INTO finished_game_moves (game_id, move_number, from_square, to_square) VALUES (?, ?, ?, ?)";
    private static final String SELECT_GAMES = "SELECT * FROM finished_games ";
    private static final String NEWEST_FIRST = " ORDER BY finished_at DESC, id LIMIT ?";
    private static final String SELECT_MOVES = "SELECT * FROM finished_game_moves WHERE game_id IN (%s) ORDER BY game_id, move_number";

    private final Database database;

    public JdbcFinishedGameRepository(Database database) {
        this.database = database;
        SchemaMigration.apply(database);
    }

    @Override
    public boolean insertIfAbsent(FinishedGame game) {
        return database.inTransaction(connection -> insertGame(connection, game) && insertMoves(connection, game));
    }

    @Override
    public Optional<FinishedGame> findById(String gameId) {
        return select("WHERE id = ?", gameId).stream().findFirst();
    }

    @Override
    public List<FinishedGame> findRecent(int limit) {
        return select(NEWEST_FIRST, limit);
    }

    @Override
    public List<FinishedGame> findRecentOf(String playerId, int limit) {
        return select("WHERE white_id = ? OR black_id = ?" + NEWEST_FIRST, playerId, playerId, limit);
    }

    private boolean insertGame(Connection connection, FinishedGame game) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_GAME)) {
            bind(statement, game.id(), game.whitePlayer().id(), game.whitePlayer().name(), game.blackPlayer().id(),
                    game.blackPlayer().name(), game.result().outcome().name(), game.result().reason(),
                    utc(game.startedAt()), utc(game.finishedAt()));
            return statement.executeUpdate() == 1;
        }
    }

    private boolean insertMoves(Connection connection, FinishedGame game) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_MOVE)) {
            for (Move move : game.moves()) {
                bind(statement, game.id(), move.number(), move.from(), move.to());
                statement.addBatch();
            }
            statement.executeBatch();
            return true;
        }
    }

    private List<FinishedGame> select(String condition, Object... values) {
        return database.inTransaction(connection -> {
            List<GameRow> rows = gameRows(connection, condition, values);
            Map<String, List<Move>> moves = movesOf(connection, rows.stream().map(GameRow::id).toList());
            return rows.stream().map(row -> row.withMoves(moves.getOrDefault(row.id(), List.of()))).toList();
        });
    }

    private List<GameRow> gameRows(Connection connection, String condition, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_GAMES + condition)) {
            bind(statement, values);
            ResultSet rows = statement.executeQuery();
            List<GameRow> games = new ArrayList<>();
            while (rows.next()) games.add(GameRow.of(rows));
            return games;
        }
    }

    private Map<String, List<Move>> movesOf(Connection connection, List<String> gameIds) throws SQLException {
        if (gameIds.isEmpty()) return Map.of();
        String placeholders = String.join(", ", Collections.nCopies(gameIds.size(), "?"));
        try (PreparedStatement statement = connection.prepareStatement(SELECT_MOVES.formatted(placeholders))) {
            bind(statement, gameIds.toArray());
            ResultSet rows = statement.executeQuery();
            List<Map.Entry<String, Move>> moves = new ArrayList<>();
            while (rows.next()) moves.add(Map.entry(rows.getString("game_id"), moveOf(rows)));
            return moves.stream().collect(Collectors.groupingBy(Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
        }
    }

    private static Move moveOf(ResultSet row) throws SQLException {
        return new Move(row.getInt("move_number"), row.getString("from_square"), row.getString("to_square"));
    }

    private static void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int index = 0; index < values.length; index++) statement.setObject(index + 1, values[index]);
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    /** A row of finished_games: the game without its moves, which live in finished_game_moves. */
    private record GameRow(String id, Player white, Player black, GameResult result, Instant startedAt, Instant finishedAt) {

        static GameRow of(ResultSet row) throws SQLException {
            return new GameRow(row.getString("id"), new Player(row.getString("white_id"), row.getString("white_name")),
                    new Player(row.getString("black_id"), row.getString("black_name")),
                    new GameResult(Outcome.valueOf(row.getString("outcome")), row.getString("reason")),
                    instant(row, "started_at"), instant(row, "finished_at"));
        }

        FinishedGame withMoves(List<Move> moves) {
            return new FinishedGame(id, white, black, moves, result, startedAt, finishedAt);
        }

        private static Instant instant(ResultSet row, String column) throws SQLException {
            return row.getObject(column, OffsetDateTime.class).toInstant();
        }
    }
}
