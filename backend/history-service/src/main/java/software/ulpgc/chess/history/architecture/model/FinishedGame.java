package software.ulpgc.chess.history.architecture.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public record FinishedGame(String id, Player whitePlayer, Player blackPlayer, List<Move> moves, GameResult result,
                           Instant startedAt, Instant finishedAt) {

    public FinishedGame {
        Objects.requireNonNull(id, "Game id is required.");
        Objects.requireNonNull(whitePlayer, "White player is required.");
        Objects.requireNonNull(blackPlayer, "Black player is required.");
        Objects.requireNonNull(result, "Only finished games are archived: the result is required.");
        Objects.requireNonNull(startedAt, "Start date is required.");
        Objects.requireNonNull(finishedAt, "End date is required.");
        moves = List.copyOf(Objects.requireNonNull(moves, "Moves are required."));
        if (whitePlayer.id().equals(blackPlayer.id())) throw new IllegalArgumentException("A player cannot play against themselves.");
        if (finishedAt.isBefore(startedAt)) throw new IllegalArgumentException("Game " + id + " cannot finish before it starts.");
        requireInOrder(moves);
    }

    public boolean involves(String playerId) {
        return whitePlayer.id().equals(playerId) || blackPlayer.id().equals(playerId);
    }

    private static void requireInOrder(List<Move> moves) {
        if (IntStream.range(0, moves.size()).anyMatch(index -> moves.get(index).number() != index + 1))
            throw new IllegalArgumentException("Moves must be numbered 1, 2, 3... in the order they were played.");
    }
}
