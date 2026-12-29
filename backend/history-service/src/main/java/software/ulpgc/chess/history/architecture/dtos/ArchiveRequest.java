package software.ulpgc.chess.history.architecture.dtos;

import software.ulpgc.chess.history.architecture.model.FinishedGame;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** The JSON of a game exactly as game-service sends it (GameResponse); board and turn are ignored. */
public record ArchiveRequest(String id, PlayerDto whitePlayer, PlayerDto blackPlayer, String status, ResultDto result,
                             List<MoveDto> moves, String createdAt, String updatedAt) {
    private static final String FINISHED = "FINISHED";

    public FinishedGame toFinishedGame() {
        if (!FINISHED.equals(status)) throw new IllegalArgumentException("Only finished games are archived: game " + id + " is " + status + ".");
        return new FinishedGame(id, required(whitePlayer, "whitePlayer").toPlayer(), required(blackPlayer, "blackPlayer").toPlayer(),
                required(moves, "moves").stream().map(MoveDto::toMove).toList(), required(result, "result").toResult(),
                Instant.parse(required(createdAt, "createdAt")), Instant.parse(required(updatedAt, "updatedAt")));
    }

    private static <T> T required(T value, String field) {
        return Objects.requireNonNull(value, field + " is required.");
    }
}
