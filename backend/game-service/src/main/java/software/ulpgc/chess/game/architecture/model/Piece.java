package software.ulpgc.chess.game.architecture.model;

import java.util.Objects;

public record Piece(PieceType type, PieceColor color) {

    public Piece {
        Objects.requireNonNull(type, "Piece type is required.");
        Objects.requireNonNull(color, "Piece color is required.");
    }

    public Piece arrivingAt(Coordinates square) {
        return isPromotedAt(square) ? new Piece(PieceType.QUEEN, color) : this;
    }

    public boolean is(PieceType type, PieceColor color) {
        return this.type == type && this.color == color;
    }

    private boolean isPromotedAt(Coordinates square) {
        return type == PieceType.PAWN && square.rank() == color.promotionRank();
    }
}
