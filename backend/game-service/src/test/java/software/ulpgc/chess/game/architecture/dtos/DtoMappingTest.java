package software.ulpgc.chess.game.architecture.dtos;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DtoMappingTest {
    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");
    private final Game game = Game.start("g1", new Player("w", "White"), new Player("b", "Black"), NOW)
            .play(Move.fromTo("e2", "e4"), NOW)
            .play(Move.fromTo("e7", "e5"), NOW);

    @Test
    void maps_a_game_in_progress() {
        GameResponse response = GameResponse.from(game);
        assertEquals("g1", response.id());
        assertEquals(new PlayerDto("w", "White"), response.whitePlayer());
        assertEquals(new PlayerDto("b", "Black"), response.blackPlayer());
        assertEquals("IN_PROGRESS", response.status());
        assertEquals("WHITE", response.turn());
        assertNull(response.result());
        assertEquals("WHITE_PAWN", response.board().get("e4"));
        assertEquals("BLACK_KING", response.board().get("e8"));
        assertEquals(32, response.board().size());
        assertEquals("2026-12-09T12:00:00Z", response.createdAt());
        assertEquals("2026-12-09T12:00:00Z", response.updatedAt());
    }

    @Test
    void maps_moves_with_number_and_color() {
        assertEquals(List.of(new MoveDto(1, "WHITE", "e2", "e4"), new MoveDto(2, "BLACK", "e7", "e5")), MoveDto.from(game.moves()));
    }

    @Test
    void maps_the_result_of_a_finished_game() {
        GameResponse response = GameResponse.from(game.finish(GameResult.resignation(PieceColor.WHITE), NOW));
        assertEquals("FINISHED", response.status());
        assertEquals(new GameResponse.ResultDto("WHITE_WINS", "RESIGNATION"), response.result());
    }

    @Test
    void requests_convert_to_the_model() {
        CreateGameRequest create = new CreateGameRequest(new PlayerDto("w", "White"), new PlayerDto("b", "Black"));
        assertEquals(new Player("w", "White"), create.white());
        assertEquals(new Player("b", "Black"), create.black());
        assertEquals(Move.fromTo("e2", "e4"), new MoveRequest("w", "e2", "e4").toMove());
        assertEquals("w", new MoveRequest("w", "e2", "e4").player());
        assertEquals("b", new ResignRequest("b").player());
    }

    @Test
    void incomplete_requests_are_rejected() {
        assertThrows(NullPointerException.class, () -> new CreateGameRequest(null, new PlayerDto("b", "Black")).white());
        assertThrows(NullPointerException.class, () -> new CreateGameRequest(new PlayerDto("w", "White"), null).black());
        assertThrows(NullPointerException.class, () -> new MoveRequest(null, "e2", "e4").player());
        assertThrows(NullPointerException.class, () -> new MoveRequest("w", null, "e4").toMove());
        assertThrows(NullPointerException.class, () -> new MoveRequest("w", "e2", null).toMove());
        assertThrows(NullPointerException.class, () -> new ResignRequest(null).player());
    }
}
