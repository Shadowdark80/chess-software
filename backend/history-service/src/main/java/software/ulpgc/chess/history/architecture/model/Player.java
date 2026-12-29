package software.ulpgc.chess.history.architecture.model;

import java.util.Objects;

public record Player(String id, String name) {

    public Player {
        Objects.requireNonNull(id, "Player id is required.");
        Objects.requireNonNull(name, "Player name is required.");
    }
}
