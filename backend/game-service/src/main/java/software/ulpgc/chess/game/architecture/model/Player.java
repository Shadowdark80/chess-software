package software.ulpgc.chess.game.architecture.model;

import java.util.Objects;

public record Player(String id, String name) {

    public Player {
        requireText(id, "Player id");
        requireText(name, "Player name");
    }

    private static void requireText(String value, String field) {
        Objects.requireNonNull(value, field + " is required.");
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank.");
    }
}
