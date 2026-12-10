package software.ulpgc.chess.game.architecture.model;

import java.util.Objects;

public record GameResult(Outcome outcome, EndReason reason) {

    public enum Outcome { WHITE_WINS, BLACK_WINS, DRAW }

    public enum EndReason { CHECKMATE, STALEMATE, RESIGNATION }

    public GameResult {
        Objects.requireNonNull(outcome, "Outcome is required.");
        Objects.requireNonNull(reason, "End reason is required.");
    }

    public static GameResult checkmate(PieceColor winner) {
        return new GameResult(victoryOf(winner), EndReason.CHECKMATE);
    }

    public static GameResult stalemate() {
        return new GameResult(Outcome.DRAW, EndReason.STALEMATE);
    }

    public static GameResult resignation(PieceColor winner) {
        return new GameResult(victoryOf(winner), EndReason.RESIGNATION);
    }

    private static Outcome victoryOf(PieceColor winner) {
        return Outcome.values()[winner.ordinal()];
    }
}
