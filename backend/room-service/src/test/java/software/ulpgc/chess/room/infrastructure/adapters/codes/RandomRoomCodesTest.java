package software.ulpgc.chess.room.infrastructure.adapters.codes;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.room.architecture.model.RoomCode;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class RandomRoomCodesTest {

    @Test
    void generates_valid_and_varied_codes() {
        RandomRoomCodes codes = new RandomRoomCodes();
        Set<RoomCode> generated = Stream.generate(codes::next).limit(200).collect(Collectors.toSet());
        assertTrue(generated.size() > 190);
        assertTrue(generated.stream().allMatch(code -> code.value().length() == RoomCode.LENGTH));
    }
}
