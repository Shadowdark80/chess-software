package software.ulpgc.chess.authentication.architecture.dtos;

import software.ulpgc.chess.authentication.architecture.model.Player;

public record MeResponse(String playerId, String username) {

    public static MeResponse from(Player player) {
        return new MeResponse(player.id().toString(), player.username());
    }
}
