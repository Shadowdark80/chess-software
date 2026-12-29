package software.ulpgc.chess.history.architecture.model;

import java.util.Objects;

public record GameResult(Outcome outcome, String reason) {

    public GameResult {
        Objects.requireNonNull(outcome, "Result outcome is required.");
        Objects.requireNonNull(reason, "Result reason is required.");
        if (reason.isBlank()) throw new IllegalArgumentException("Result reason cannot be empty.");
    }
}
