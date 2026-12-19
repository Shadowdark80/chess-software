package software.ulpgc.chess.authentication.architecture.model;

import java.util.Objects;
import java.util.UUID;

/** The player an account belongs to, as player-service knows it. */
public record Player(UUID id, String username) {

    public Player {
        Objects.requireNonNull(id, "Player id is required.");
        Objects.requireNonNull(username, "username is required.");
    }
}
