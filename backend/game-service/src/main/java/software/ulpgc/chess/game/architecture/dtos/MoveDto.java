package software.ulpgc.chess.game.architecture.dtos;

import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import java.util.List;
import java.util.stream.IntStream;

public record MoveDto(int number, String color, String from, String to) {

    public static List<MoveDto> from(List<Move> moves) {
        return IntStream.range(0, moves.size())
                .mapToObj(index -> from(index, moves.get(index)))
                .toList();
    }

    private static MoveDto from(int index, Move move) {
        return new MoveDto(index + 1, PieceColor.toMoveAfter(index).name(), move.from().toString(), move.to().toString());
    }
}
