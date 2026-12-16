package software.ulpgc.chess.player.architecture.dtos;

import java.util.Objects;

public record CreatePlayerRequest(String username) {

    public String requiredUsername() {
        return Objects.requireNonNull(username, "username is required.");
    }
}
