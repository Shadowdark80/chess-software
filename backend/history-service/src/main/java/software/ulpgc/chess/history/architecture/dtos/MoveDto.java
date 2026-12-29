package software.ulpgc.chess.history.architecture.dtos;

import software.ulpgc.chess.history.architecture.model.Move;

public record MoveDto(int number, String color, String from, String to) {

    public static MoveDto from(Move move) {
        return new MoveDto(move.number(), move.color().name(), move.from(), move.to());
    }

    public Move toMove() {
        return new Move(number, from, to);
    }
}
