package software.ulpgc.chess.history.infrastructure.adapters.persistence;

import software.ulpgc.chess.history.architecture.model.FinishedGame;
import software.ulpgc.chess.history.architecture.ports.out.FinishedGameRepositoryPort;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class InMemoryFinishedGameRepository implements FinishedGameRepositoryPort {
    private static final Comparator<FinishedGame> NEWEST_FIRST =
            Comparator.comparing(FinishedGame::finishedAt).reversed().thenComparing(FinishedGame::id);

    private final Map<String, FinishedGame> games = new ConcurrentHashMap<>();

    @Override
    public boolean insertIfAbsent(FinishedGame game) {
        return games.putIfAbsent(game.id(), game) == null;
    }

    @Override
    public Optional<FinishedGame> findById(String gameId) {
        return Optional.ofNullable(games.get(gameId));
    }

    @Override
    public List<FinishedGame> findRecent(int limit) {
        return newest(game -> true, limit);
    }

    @Override
    public List<FinishedGame> findRecentOf(String playerId, int limit) {
        return newest(game -> game.involves(playerId), limit);
    }

    private List<FinishedGame> newest(Predicate<FinishedGame> filter, int limit) {
        return games.values().stream().filter(filter).sorted(NEWEST_FIRST).limit(limit).toList();
    }
}
