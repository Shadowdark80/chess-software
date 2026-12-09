package software.ulpgc.chess.game.architecture.model;

import java.util.Objects;

public record Move(Coordinates from, Coordinates to) {

    public Move {
        Objects.requireNonNull(from, "Origin square is required.");
        Objects.requireNonNull(to, "Destination square is required.");
        if (from.equals(to)) throw new IllegalArgumentException("A move must change the piece's position: " + from);
    }

    public static Move fromTo(String from, String to) {
        return new Move(Coordinates.fromString(from), Coordinates.fromString(to));
    }

    public int fileDelta() {
        return to.file().ordinal() - from.file().ordinal();
    }

    public int rankDelta() {
        return to.rank().ordinal() - from.rank().ordinal();
    }

    public boolean isStraight() {
        return fileDelta() == 0 || rankDelta() == 0;
    }

    public boolean isDiagonal() {
        return Math.abs(fileDelta()) == Math.abs(rankDelta());
    }

    public boolean isKnightJump() {
        return Math.abs(fileDelta() * rankDelta()) == 2;
    }

    public boolean isKingStep() {
        return distance() == 1;
    }

    public int distance() {
        return Math.max(Math.abs(fileDelta()), Math.abs(rankDelta()));
    }

    @Override
    public String toString() {
        return from + "-" + to;
    }
}
