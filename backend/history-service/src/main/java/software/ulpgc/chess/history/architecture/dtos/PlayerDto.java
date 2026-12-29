package software.ulpgc.chess.history.architecture.dtos;

import software.ulpgc.chess.history.architecture.model.Player;

public record PlayerDto(String id, String name) {

    public static PlayerDto from(Player player) {
        return new PlayerDto(player.id(), player.name());
    }

    public Player toPlayer() {
        return new Player(id, name);
    }
}
