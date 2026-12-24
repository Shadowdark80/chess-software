package software.ulpgc.chess.room.infrastructure.adapters.codes;

import software.ulpgc.chess.room.architecture.model.RoomCode;
import software.ulpgc.chess.room.architecture.ports.out.RoomCodeGenerator;

import java.security.SecureRandom;
import java.util.stream.Collectors;

public class RandomRoomCodes implements RoomCodeGenerator {
    private final SecureRandom random = new SecureRandom();

    @Override
    public RoomCode next() {
        return new RoomCode(random.ints(RoomCode.LENGTH, 0, RoomCode.ALPHABET.length())
                .mapToObj(index -> String.valueOf(RoomCode.ALPHABET.charAt(index)))
                .collect(Collectors.joining()));
    }
}
