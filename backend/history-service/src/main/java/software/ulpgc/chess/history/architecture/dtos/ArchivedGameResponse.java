package software.ulpgc.chess.history.architecture.dtos;

import software.ulpgc.chess.history.architecture.model.FinishedGame;

import java.util.List;

public record ArchivedGameResponse(String id, PlayerDto whitePlayer, PlayerDto blackPlayer, ResultDto result, List<MoveDto> moves,
                                   String startedAt, String finishedAt) {

    public static ArchivedGameResponse from(FinishedGame game) {
        return new ArchivedGameResponse(game.id(), PlayerDto.from(game.whitePlayer()), PlayerDto.from(game.blackPlayer()),
                ResultDto.from(game.result()), game.moves().stream().map(MoveDto::from).toList(),
                game.startedAt().toString(), game.finishedAt().toString());
    }

    public static List<ArchivedGameResponse> from(List<FinishedGame> games) {
        return games.stream().map(ArchivedGameResponse::from).toList();
    }
}
