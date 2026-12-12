package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public record GameResponse(String id, PlayerDto whitePlayer, PlayerDto blackPlayer, String status, String turn,
                           ResultDto result, Map<String, String> board, List<MoveDto> moves,
                           String createdAt, String updatedAt) {

    public record ResultDto(String outcome, String reason) {
        static ResultDto from(GameResult result) {
            return new ResultDto(result.outcome().name(), result.reason().name());
        }
    }

    public static GameResponse from(Game game) {
        return new GameResponse(game.id(), PlayerDto.from(game.whitePlayer()), PlayerDto.from(game.blackPlayer()),
                game.status().name(), game.turn().name(), game.finalResult().map(ResultDto::from).orElse(null),
                boardOf(game.board()), MoveDto.from(game.moves()),
                game.createdAt().toString(), game.updatedAt().toString());
    }

    private static Map<String, String> boardOf(Board board) {
        return board.pieces().entrySet().stream().collect(Collectors.toMap(
                entry -> entry.getKey().toString(),
                entry -> entry.getValue().color() + "_" + entry.getValue().type(),
                (first, second) -> first,
                TreeMap::new));
    }
}
