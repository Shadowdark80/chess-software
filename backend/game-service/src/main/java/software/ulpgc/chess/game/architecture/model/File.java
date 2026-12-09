package software.ulpgc.chess.game.architecture.model;

import java.util.Arrays;
import java.util.Optional;

public enum File {
    A, B, C, D, E, F, G, H;

    public static File fromChar(char letter) {
        return Arrays.stream(values())
                .filter(file -> file.letter() == Character.toLowerCase(letter))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid file: " + letter + ". Must be between a and h."));
    }

    public static Optional<File> fromIndex(int index) {
        return Arrays.stream(values()).filter(file -> file.ordinal() == index).findFirst();
    }

    public char letter() {
        return Character.toLowerCase(name().charAt(0));
    }
}
