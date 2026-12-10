package software.ulpgc.chess.game.architecture.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public record Game(String id, Player whitePlayer, Player blackPlayer, List<Move> moves, Board board,
                   GameResult result, Instant createdAt, Instant updatedAt) {

    public Game {
        Objects.requireNonNull(id, "Game id is required.");
        Objects.requireNonNull(whitePlayer, "White player is required.");
        Objects.requireNonNull(blackPlayer, "Black player is required.");
        Objects.requireNonNull(board, "Board is required.");
        Objects.requireNonNull(createdAt, "Creation date is required.");
        Objects.requireNonNull(updatedAt, "Update date is required.");
        if (whitePlayer.id().equals(blackPlayer.id())) throw new IllegalArgumentException("A player cannot play against themselves.");
        moves = List.copyOf(moves);
    }

    public static Game start(String id, Player whitePlayer, Player blackPlayer, Instant now) {
        return new Game(id, whitePlayer, blackPlayer, List.of(), BoardFactory.createStandardBoard(), null, now, now);
    }

    public GameStatus status() {
        return finalResult().map(finished -> GameStatus.FINISHED).orElse(GameStatus.IN_PROGRESS);
    }

    public Optional<GameResult> finalResult() {
        return Optional.ofNullable(result);
    }

    public boolean isFinished() {
        return status() == GameStatus.FINISHED;
    }

    public PieceColor turn() {
        return PieceColor.toMoveAfter(moves.size());
    }

    public PieceColor colorOf(String playerId) {
        return Optional.ofNullable(Map.of(whitePlayer.id(), PieceColor.WHITE, blackPlayer.id(), PieceColor.BLACK).get(playerId))
                .orElseThrow(() -> new IllegalStateException("Player " + playerId + " does not play in game " + id + "."));
    }

    public Game requireInProgress() {
        if (isFinished()) throw new IllegalStateException("Game " + id + " is already finished.");
        return this;
    }

    public Game play(Move move, Instant now) {
        List<Move> played = Stream.concat(moves.stream(), Stream.of(move)).toList();
        return new Game(id, whitePlayer, blackPlayer, played, board.apply(move), null, createdAt, now);
    }

    public Game finish(GameResult finalResult, Instant now) {
        return new Game(id, whitePlayer, blackPlayer, moves, board, Objects.requireNonNull(finalResult), createdAt, now);
    }
}
