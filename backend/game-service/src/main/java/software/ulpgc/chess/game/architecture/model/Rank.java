package software.ulpgc.chess.game.architecture.model;

import java.util.Arrays;
import java.util.Optional;

public enum Rank {
    RANK_1, RANK_2, RANK_3, RANK_4, RANK_5, RANK_6, RANK_7, RANK_8;

    public static Rank fromInt(int number) {
        return fromIndex(number - 1)
                .orElseThrow(() -> new IllegalArgumentException("Invalid rank: " + number + ". Must be between 1 and 8."));
    }

    public static Optional<Rank> fromIndex(int index) {
        return Arrays.stream(values()).filter(rank -> rank.ordinal() == index).findFirst();
    }

    public int number() {
        return ordinal() + 1;
    }
}
