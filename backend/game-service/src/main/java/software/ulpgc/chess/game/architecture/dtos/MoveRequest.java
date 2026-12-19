package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Move;

import java.util.Objects;

public record MoveRequest(String from, String to) {

    public Move toMove() {
        return Move.fromTo(Objects.requireNonNull(from, "from is required."), Objects.requireNonNull(to, "to is required."));
    }
}
