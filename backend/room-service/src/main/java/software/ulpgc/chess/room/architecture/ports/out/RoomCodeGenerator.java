package software.ulpgc.chess.room.architecture.ports.out;

import software.ulpgc.chess.room.architecture.model.RoomCode;

@FunctionalInterface
public interface RoomCodeGenerator {
    RoomCode next();
}
