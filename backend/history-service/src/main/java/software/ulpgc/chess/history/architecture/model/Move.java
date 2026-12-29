package software.ulpgc.chess.history.architecture.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record Move(int number, String from, String to) {
    private static final Pattern SQUARE = Pattern.compile("[a-h][1-8]");

    public Move {
        if (number < 1) throw new IllegalArgumentException("Move numbers start at 1, not " + number + ".");
        requireSquare(from);
        requireSquare(to);
    }

    public PieceColor color() {
        return PieceColor.ofMove(number);
    }

    private static void requireSquare(String square) {
        if (!SQUARE.matcher(Objects.requireNonNull(square, "Move squares are required.")).matches())
            throw new IllegalArgumentException("'" + square + "' is not a square from a1 to h8.");
    }
}
