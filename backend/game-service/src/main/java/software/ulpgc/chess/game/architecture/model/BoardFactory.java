package software.ulpgc.chess.game.architecture.model;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static software.ulpgc.chess.game.architecture.model.PieceType.*;

public final class BoardFactory {
    private static final List<PieceType> BACK_RANK = List.of(ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK);

    private BoardFactory() {
    }

    public static Board createStandardBoard() {
        return new Board(Stream.of(
                        row(Rank.RANK_1, file -> new Piece(BACK_RANK.get(file.ordinal()), PieceColor.WHITE)),
                        row(Rank.RANK_2, file -> new Piece(PAWN, PieceColor.WHITE)),
                        row(Rank.RANK_7, file -> new Piece(PAWN, PieceColor.BLACK)),
                        row(Rank.RANK_8, file -> new Piece(BACK_RANK.get(file.ordinal()), PieceColor.BLACK)))
                .flatMap(map -> map.entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    private static Map<Coordinates, Piece> row(Rank rank, Function<File, Piece> pieceFor) {
        return Arrays.stream(File.values())
                .collect(Collectors.toMap(file -> new Coordinates(file, rank), pieceFor));
    }
}
