package software.ulpgc.chess.history.architecture.ports.in;

import software.ulpgc.chess.history.architecture.model.FinishedGame;

import java.util.List;

public interface HistoryService {
    boolean archive(FinishedGame game);

    FinishedGame find(String gameId);

    List<FinishedGame> recent(int limit);

    List<FinishedGame> recentOf(String playerId, int limit);
}
