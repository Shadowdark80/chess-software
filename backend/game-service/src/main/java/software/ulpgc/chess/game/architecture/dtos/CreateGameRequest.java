package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Player;

import java.util.Objects;

public record CreateGameRequest(PlayerDto whitePlayer, PlayerDto blackPlayer) {

    public Player white() {
        return Objects.requireNonNull(whitePlayer, "whitePlayer is required.").toPlayer();
    }

    public Player black() {
        return Objects.requireNonNull(blackPlayer, "blackPlayer is required.").toPlayer();
    }
}
