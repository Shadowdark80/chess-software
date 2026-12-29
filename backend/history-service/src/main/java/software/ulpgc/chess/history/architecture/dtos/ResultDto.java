package software.ulpgc.chess.history.architecture.dtos;

import software.ulpgc.chess.history.architecture.model.GameResult;
import software.ulpgc.chess.history.architecture.model.Outcome;

import java.util.Objects;

public record ResultDto(String outcome, String reason) {

    public static ResultDto from(GameResult result) {
        return new ResultDto(result.outcome().name(), result.reason());
    }

    public GameResult toResult() {
        return new GameResult(Outcome.valueOf(Objects.requireNonNull(outcome, "Result outcome is required.")), reason);
    }
}
