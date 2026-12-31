package software.ulpgc.chess.game.architecture.domain;

import software.ulpgc.chess.game.architecture.model.Game;
import software.ulpgc.chess.game.architecture.model.GameResult;
import software.ulpgc.chess.game.architecture.model.Move;
import software.ulpgc.chess.game.architecture.model.PieceColor;
import software.ulpgc.chess.game.architecture.model.Player;
import software.ulpgc.chess.game.architecture.ports.in.GameService;
import software.ulpgc.chess.game.architecture.ports.out.GameRepositoryPort;

import java.time.Clock;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Supplier;

public class GameUseCase implements GameService {
    private final GameRepositoryPort repository;
    private final GameFinishedObservable gameFinished;
    private final GameUpdatedObservable gameUpdated;
    private final Supplier<String> idGenerator;
    private final Clock clock;
    private final MoveValidator validator;
    private final GameReferee referee;

    public GameUseCase(GameRepositoryPort repository, GameFinishedObservable gameFinished, Supplier<String> idGenerator, Clock clock) {
        this(repository, gameFinished, new GameUpdatedObservable(), idGenerator, clock);
    }

    public GameUseCase(GameRepositoryPort repository, GameFinishedObservable gameFinished, GameUpdatedObservable gameUpdated,
                       Supplier<String> idGenerator, Clock clock) {
        this.repository = repository;
        this.gameFinished = gameFinished;
        this.gameUpdated = gameUpdated;
        this.idGenerator = idGenerator;
        this.clock = clock;
        MovementRule movements = new PieceMovements();
        KingSafety kingSafety = new KingSafety(movements);
        this.validator = new MoveValidator(movements, kingSafety);
        this.referee = new GameReferee(validator, kingSafety);
    }

    @Override
    public Game create(String creatorId, Player whitePlayer, Player blackPlayer) {
        Game game = Game.start(idGenerator.get(), whitePlayer, blackPlayer, clock.instant());
        requirePlayer(game, creatorId);
        return store(game);
    }

    @Override
    public Game get(String gameId) {
        return repository.findById(gameId).orElseThrow(() -> new NoSuchElementException("Game " + gameId + " does not exist."));
    }

    @Override
    public Game move(String gameId, String playerId, Move move) {
        Game game = get(gameId).requireInProgress();
        PieceColor mover = game.colorOf(playerId);
        requireTurn(game, mover);
        validator.validate(game.board(), move, mover);
        Game played = game.play(move, clock.instant());
        return store(referee.verdict(played.board(), played.turn()).map(result -> played.finish(result, clock.instant())).orElse(played));
    }

    @Override
    public Game resign(String gameId, String playerId) {
        Game game = get(gameId).requireInProgress();
        return store(game.finish(GameResult.resignation(game.colorOf(playerId).opposite()), clock.instant()));
    }

    private void requirePlayer(Game game, String playerId) {
        game.colorOf(playerId);
    }

    private void requireTurn(Game game, PieceColor mover) {
        if (game.turn() != mover) throw new IllegalStateException("It is not your turn: " + game.turn() + " must move.");
    }

    private Game store(Game game) {
        repository.save(game);
        gameUpdated.notifyGameUpdated(game);
        Optional.of(game).filter(Game::isFinished).ifPresent(gameFinished::notifyGameFinished);
        return game;
    }
}
