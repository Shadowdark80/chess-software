package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Player;

public record PlayerDto(String id, String name) {

    public static PlayerDto from(Player player) {
        return new PlayerDto(player.id(), player.name());
    }

    public Player toPlayer() {
        return new Player(id, name);
    }
}
