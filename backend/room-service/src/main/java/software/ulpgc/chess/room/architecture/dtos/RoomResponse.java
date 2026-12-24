package software.ulpgc.chess.room.architecture.dtos;

import software.ulpgc.chess.room.architecture.model.Room;

import java.util.List;

public record RoomResponse(String code, PlayerDto host, PlayerDto guest, String status, String gameId, String createdAt) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.code().value(), PlayerDto.from(room.host()), room.rival().map(PlayerDto::from).orElse(null),
                room.status().name(), room.game().orElse(null), room.createdAt().toString());
    }

    public static List<RoomResponse> from(List<Room> rooms) {
        return rooms.stream().map(RoomResponse::from).toList();
    }
}
