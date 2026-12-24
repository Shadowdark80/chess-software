package software.ulpgc.chess.room.architecture.ports.in;

import software.ulpgc.chess.room.architecture.model.Player;
import software.ulpgc.chess.room.architecture.model.Room;

import java.util.List;

public interface RoomService {
    Room open(Player host);

    Room join(String code, Player guest, String guestToken);

    Room close(String code, Player host);

    Room find(String code);

    List<Room> waiting();
}
