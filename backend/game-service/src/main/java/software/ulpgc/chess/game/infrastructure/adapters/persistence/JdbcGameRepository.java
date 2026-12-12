package software.ulpgc.chess.game.infrastructure.adapters.persistence;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.ports.out.GameRepositoryPort;

import java.util.Optional;

public class JdbcGameRepository implements GameRepositoryPort {
    private final Database database;
    private final JdbcGameWriter writer = new JdbcGameWriter();
    private final JdbcGameReader reader = new JdbcGameReader();

    public JdbcGameRepository(Database database) {
        this.database = database;
        SchemaMigration.apply(database);
    }

    @Override
    public void save(Game game) {
        database.inTransaction(connection -> {
            writer.write(connection, game);
            return game;
        });
    }

    @Override
    public Optional<Game> findById(String gameId) {
        return database.inTransaction(connection -> reader.read(connection, gameId));
    }
}
