package software.ulpgc.chess.game.architecture.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

public record Board(Map<Coordinates, Piece> pieces) {

    public Board {
        pieces = Map.copyOf(Objects.requireNonNull(pieces, "Pieces map is required."));
    }

    public Optional<Piece> pieceAt(Coordinates square) {
        return Optional.ofNullable(pieces.get(square));
    }

    public boolean isEmpty(Coordinates square) {
        return !pieces.containsKey(square);
    }

    public boolean isOccupiedBy(Coordinates square, PieceColor color) {
        return pieceAt(square).filter(piece -> piece.color() == color).isPresent();
    }

    public boolean isPathClear(Move move) {
        int fileStep = Integer.signum(move.fileDelta());
        int rankStep = Integer.signum(move.rankDelta());
        return IntStream.range(1, move.distance())
                .mapToObj(step -> move.from().offset(fileStep * step, rankStep * step).orElseThrow())
                .allMatch(this::isEmpty);
    }

    public List<Coordinates> squaresOf(PieceColor color) {
        return pieces.keySet().stream().filter(square -> isOccupiedBy(square, color)).toList();
    }

    public Optional<Coordinates> kingOf(PieceColor color) {
        return pieces.entrySet().stream()
                .filter(entry -> entry.getValue().is(PieceType.KING, color))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public Board apply(Move move) {
        Piece moving = pieceAt(move.from()).orElseThrow(() -> new IllegalArgumentException("No piece at " + move.from()));
        Map<Coordinates, Piece> next = new HashMap<>(pieces);
        next.remove(move.from());
        next.put(move.to(), moving.arrivingAt(move.to()));
        return new Board(next);
    }

    public Board applyAll(List<Move> moves) {
        return moves.stream().reduce(this, Board::apply, (first, second) -> second);
    }
}
