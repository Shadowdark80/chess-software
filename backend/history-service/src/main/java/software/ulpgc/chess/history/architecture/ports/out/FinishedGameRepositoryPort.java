package software.ulpgc.chess.history.architecture.ports.out;

import software.ulpgc.chess.history.architecture.model.FinishedGame;

import java.util.List;
import java.util.Optional;

public interface FinishedGameRepositoryPort {
    boolean insertIfAbsent(FinishedGame game);

    Optional<FinishedGame> findById(String gameId);

    List<FinishedGame> findRecent(int limit);

    List<FinishedGame> findRecentOf(String playerId, int limit);
}
