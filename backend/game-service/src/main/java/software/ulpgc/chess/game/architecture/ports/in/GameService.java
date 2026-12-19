package software.ulpgc.chess.game.architecture.ports.in;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.Player;

public interface GameService {
    Game create(String creatorId, Player whitePlayer, Player blackPlayer);

    Game get(String gameId);

    Game move(String gameId, String playerId, Move move);

    Game resign(String gameId, String playerId);
}
