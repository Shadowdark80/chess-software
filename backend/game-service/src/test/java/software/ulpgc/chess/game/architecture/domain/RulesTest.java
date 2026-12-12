package software.ulpgc.chess.game.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.game.architecture.model.Board;
import software.ulpgc.chess.game.architecture.model.BoardFactory;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.game.TestBoards.board;

class RulesTest {
    private final PieceMovements movements = new PieceMovements();
    private final KingSafety kingSafety = new KingSafety(movements);
    private final MoveValidator validator = new MoveValidator(movements, kingSafety);
    private final GameReferee referee = new GameReferee(validator, kingSafety);

    @Test
    void detects_check() {
        assertTrue(kingSafety.isInCheck(board("wKe1", "bRe8"), PieceColor.WHITE));
        assertTrue(kingSafety.isInCheck(board("wKe1", "bPd2"), PieceColor.WHITE));
        assertFalse(kingSafety.isInCheck(board("wKe1", "wPe2", "bRe8"), PieceColor.WHITE));
        assertFalse(kingSafety.isInCheck(board("wRa1"), PieceColor.WHITE));
    }

    @Test
    void accepts_legal_moves() {
        assertTrue(validator.isLegal(BoardFactory.createStandardBoard(), Move.fromTo("e2", "e4"), PieceColor.WHITE));
        assertDoesNotThrow(() -> validator.validate(BoardFactory.createStandardBoard(), Move.fromTo("g8", "f6"), PieceColor.BLACK));
    }

    @Test
    void explains_why_a_move_is_illegal() {
        Board standard = BoardFactory.createStandardBoard();
        assertViolation("no piece of yours", standard, Move.fromTo("e4", "e5"), PieceColor.WHITE);
        assertViolation("no piece of yours", standard, Move.fromTo("e7", "e5"), PieceColor.WHITE);
        assertViolation("own piece", standard, Move.fromTo("a1", "a2"), PieceColor.WHITE);
        assertViolation("cannot move that way", standard, Move.fromTo("e2", "e5"), PieceColor.WHITE);
        assertViolation("king in check", board("wKe1", "wBe2", "bRe8"), Move.fromTo("e2", "d3"), PieceColor.WHITE);
        assertViolation("king in check", board("wKe1", "bRd8"), Move.fromTo("e1", "d1"), PieceColor.WHITE);
    }

    @Test
    void detects_fools_mate() {
        Board board = BoardFactory.createStandardBoard().applyAll(List.of(
                Move.fromTo("f2", "f3"), Move.fromTo("e7", "e5"), Move.fromTo("g2", "g4"), Move.fromTo("d8", "h4")));
        assertEquals(Optional.of(GameResult.checkmate(PieceColor.BLACK)), referee.verdict(board, PieceColor.WHITE));
    }

    @Test
    void detects_stalemate() {
        assertEquals(Optional.of(GameResult.stalemate()), referee.verdict(board("bKa8", "wKc7", "wQb6"), PieceColor.BLACK));
    }

    @Test
    void check_with_an_escape_is_not_the_end() {
        assertEquals(Optional.empty(), referee.verdict(board("wKe1", "bRe8"), PieceColor.WHITE));
        assertEquals(Optional.empty(), referee.verdict(BoardFactory.createStandardBoard(), PieceColor.WHITE));
    }

    private void assertViolation(String expected, Board board, Move move, PieceColor mover) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> validator.validate(board, move, mover));
        assertTrue(error.getMessage().contains(expected), error.getMessage());
        assertFalse(validator.isLegal(board, move, mover));
    }
}
