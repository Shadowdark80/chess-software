package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Move;

import java.util.Objects;

public record MoveRequest(String playerId, String from, String to) {

    public String player() {
        return Objects.requireNonNull(playerId, "playerId is required.");
    }

    public Move toMove() {
        return Move.fromTo(Objects.requireNonNull(from, "from is required."), Objects.requireNonNull(to, "to is required."));
    }
}
