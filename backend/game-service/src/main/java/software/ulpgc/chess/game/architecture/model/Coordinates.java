package software.ulpgc.chess.game.architecture.model;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Coordinates(File file, Rank rank) {
    private static final List<Coordinates> ALL = Arrays.stream(File.values())
            .flatMap(file -> Arrays.stream(Rank.values()).map(rank -> new Coordinates(file, rank)))
            .toList();

    public Coordinates {
        Objects.requireNonNull(file, "File is required.");
        Objects.requireNonNull(rank, "Rank is required.");
    }

    public static Coordinates fromString(String notation) {
        Objects.requireNonNull(notation, "Square is required.");
        requireTwoCharacters(notation);
        return new Coordinates(File.fromChar(notation.charAt(0)), Rank.fromInt(Character.getNumericValue(notation.charAt(1))));
    }

    public static List<Coordinates> all() {
        return ALL;
    }

    public Optional<Coordinates> offset(int files, int ranks) {
        return File.fromIndex(file.ordinal() + files)
                .flatMap(newFile -> Rank.fromIndex(rank.ordinal() + ranks).map(newRank -> new Coordinates(newFile, newRank)));
    }

    @Override
    public String toString() {
        return String.valueOf(file.letter()) + rank.number();
    }

    private static void requireTwoCharacters(String notation) {
        if (notation.length() != 2) throw new IllegalArgumentException("Invalid square '" + notation + "'. Use notation like e4.");
    }
}
