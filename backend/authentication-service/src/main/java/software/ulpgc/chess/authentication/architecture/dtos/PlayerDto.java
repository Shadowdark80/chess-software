package software.ulpgc.chess.authentication.architecture.dtos;

import software.ulpgc.chess.authentication.architecture.model.Player;

public record PlayerDto(String id, String username) {

    public static PlayerDto from(Player player) {
        return new PlayerDto(player.id().toString(), player.username());
    }
}
