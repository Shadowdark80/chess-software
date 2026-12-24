package software.ulpgc.chess.room.architecture.dtos;

import software.ulpgc.chess.room.architecture.model.Player;

public record PlayerDto(String id, String name) {

    public static PlayerDto from(Player player) {
        return new PlayerDto(player.id(), player.name());
    }
}
