package software.ulpgc.chess.game.architecture.dtos;

import java.util.Objects;

public record ResignRequest(String playerId) {

    public String player() {
        return Objects.requireNonNull(playerId, "playerId is required.");
    }
}
