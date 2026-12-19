package software.ulpgc.chess.authentication.architecture.model;

import java.util.Objects;

public record Session(String token, Player player) {

    public Session {
        Objects.requireNonNull(token, "Token is required.");
        Objects.requireNonNull(player, "Player is required.");
    }
}
