package software.ulpgc.chess.game.architecture.model;

public enum PieceColor {
    WHITE(1, Rank.RANK_2, Rank.RANK_8),
    BLACK(-1, Rank.RANK_7, Rank.RANK_1);

    private final int direction;
    private final Rank pawnStartRank;
    private final Rank promotionRank;

    PieceColor(int direction, Rank pawnStartRank, Rank promotionRank) {
        this.direction = direction;
        this.pawnStartRank = pawnStartRank;
        this.promotionRank = promotionRank;
    }

    public static PieceColor toMoveAfter(int playedMoves) {
        return values()[playedMoves % 2];
    }

    public int direction() {
        return direction;
    }

    public Rank pawnStartRank() {
        return pawnStartRank;
    }

    public Rank promotionRank() {
        return promotionRank;
    }

    public PieceColor opposite() {
        return values()[1 - ordinal()];
    }
}
