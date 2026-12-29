package software.ulpgc.chess.history.architecture.model;

public enum PieceColor {
    WHITE, BLACK;

    public static PieceColor ofMove(int number) {
        return values()[(number + 1) % 2];
    }
}
