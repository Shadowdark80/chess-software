package software.ulpgc.chess.player.architecture.dtos;

import software.ulpgc.chess.player.architecture.model.Player;

public record PlayerResponse(String id, String username, String createdAt) {

    public static PlayerResponse from(Player player) {
        return new PlayerResponse(player.id().toString(), player.username(), player.createdAt().toString());
    }
}
