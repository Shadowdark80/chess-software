package software.ulpgc.chess.history.architecture.domain;

import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.ports.in.HistoryService;
import software.ulpgc.chess.history.architecture.ports.out.FinishedGameRepositoryPort;

import java.util.List;
import java.util.NoSuchElementException;

public class HistoryUseCase implements HistoryService {
    public static final int MAX_LIMIT = 100;

    private final FinishedGameRepositoryPort repository;

    public HistoryUseCase(FinishedGameRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public boolean archive(FinishedGame game) {
        return repository.insertIfAbsent(game);
    }

    @Override
    public FinishedGame find(String gameId) {
        return repository.findById(gameId).orElseThrow(() -> new NoSuchElementException("Game " + gameId + " is not in the history."));
    }

    @Override
    public List<FinishedGame> recent(int limit) {
        return repository.findRecent(requireValid(limit));
    }

    @Override
    public List<FinishedGame> recentOf(String playerId, int limit) {
        return repository.findRecentOf(playerId, requireValid(limit));
    }

    private static int requireValid(int limit) {
        if (Math.clamp(limit, 1, MAX_LIMIT) != limit) throw new IllegalArgumentException("The limit must be between 1 and " + MAX_LIMIT + ".");
        return limit;
    }
}
