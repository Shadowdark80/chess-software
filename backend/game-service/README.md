# game-service

Microservice with the **game logic** of `chess-software`: it creates games between two players, validates and records moves, controls turns, detects checkmate and stalemate, lets a player resign and notifies `history-service` when a game ends.

It does not manage rooms or player profiles. `room-service` calls it when the rival joins a room, and player profiles live in `player-service`. From the players, this service only stores the id and name it receives.

## Hexagonal architecture

```
software.ulpgc.chess.game
├── Main                              composition: picks adapters from the environment and starts
├── architecture                      standard Java only, does not know infrastructure
│   ├── model                         Game, Board, BoardFactory, Move, Piece, Player, Coordinates,
│   │                                 File, Rank, PieceColor, PieceType, GameStatus, GameResult
│   ├── domain                        GameUseCase (use case), GameFinishedObservable, GameUpdatedObservable,
│   │                                 MoveValidator, GameReferee, KingSafety, PieceMovements, PawnMovement,
│   │                                 MovementRule
│   ├── ports
│   │   ├── in                        GameService
│   │   └── out                       GameRepositoryPort, GameFinishedListener, GameUpdatedListener,
│   │                                 TokenVerifier
│   └── dtos                          CreateGameRequest, MoveRequest, GameResponse,
│                                     MoveDto, PlayerDto, ErrorResponse
└── infrastructure/adapters
    ├── http                          GameHttpServer, GameController, BearerAuthentication,
    │                                 ErrorHandler (Javalin + Gson)
    ├── persistence                   JdbcGameRepository (PostgreSQL), InMemoryGameRepository,
    │                                 Database, SchemaMigration, JdbcGameReader, JdbcGameWriter
    ├── history                       HistoryServiceListener, LoggingGameFinishedListener
    ├── realtime                      RealtimeServiceListener
    └── security                      JwtTokenVerifier
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- `GameUseCase` only knows the ports, so any adapter can be replaced by a test double. The tests use `InMemoryGameRepository` and listeners that are lambdas.
- **Strategy and OCP:** each piece type has its `MovementRule` in a `Map<PieceType, MovementRule>`. Adding a rule does not require touching a `switch`.
- **Immutability:** `Game` and `Board` are records. Each move returns a new game.

### Observer: who is told when a game ends

When a move ends the game (checkmate or stalemate) or a player resigns, other parts of the system must know: history-service and the log. The use case must not depend on any of them, so this is the **Observer** pattern of the course:

| Role in the pattern | Class | Where |
|---|---|---|
| Observer (the update interface) | `GameFinishedListener` with `onGameFinished(Game)` | `architecture/ports/out` |
| Observable (keeps the list and notifies) | `GameFinishedObservable` with `subscribe`, `unsubscribe` and `notifyGameFinished` | `architecture/domain` |
| Concrete observers | `HistoryServiceListener` (sends the game to history-service), `LoggingGameFinishedListener` (writes it in the log) | `infrastructure/adapters/history` |

- `GameUseCase` receives the observable and calls `notifyGameFinished` once, after saving a game that has just finished. It does not know which listeners exist.
- `Main` subscribes them: the log always, and the history-service listener only if `HISTORY_SERVICE_URL` is set. Adding a new observer means writing a class and one line in `Main`, without touching the use case (**OCP**).
- The observable only depends on the interface (**DIP**), which avoids a circular reference between the game and whoever observes it.
- Listeners are notified in the order they subscribed. If one throws an exception, it is logged and the next ones are still notified; the move that finished the game is not affected.
- The method is called `notifyGameFinished` and not `notifyAll`, which already exists in `Object` with another meaning.

### Observer: who is told about every change

realtime-service needs every change of a game (creation, each move and the end) to send it live to the players and spectators. This is a second, separate event with the same roles:

| Role in the pattern | Class | Where |
|---|---|---|
| Observer | `GameUpdatedListener` with `onGameUpdated(Game)` | `architecture/ports/out` |
| Observable | `GameUpdatedObservable` with `subscribe`, `unsubscribe` and `notifyGameUpdated` | `architecture/domain` |
| Concrete observer | `RealtimeServiceListener`: `POST {REALTIME_SERVICE_URL}/notices` with `{"channel":"games","id":…,"event":"GAME_UPDATED","data":<the game>}` | `infrastructure/adapters/realtime` |

- **Why two events and not one listener with two methods (ISP, SRP):** history-service only wants finished games and realtime-service wants all changes. A single `GameListener` with `onGameUpdated` and `onGameFinished` would force `HistoryServiceListener` to implement a method it does not need, and a change for one of them would touch the other. Each interface has one method and one reason to change, and the history-service listener was not modified at all.
- `GameUseCase.store` notifies `notifyGameUpdated` after every save, and `notifyGameFinished` as well when the game has just ended. The constructor without the second observable (used by the existing tests) creates an empty one.
- `RealtimeServiceListener` is asynchronous (2 s timeout) and does **not** retry: a late notice is worthless, because the browser asks for the current game whenever it reconnects. If realtime-service is down, the error is logged and the move is answered as usual.
- `Main` subscribes it only if `REALTIME_SERVICE_URL` is set.

## HTTP contract

All routes accept and return JSON. nginx forwards `/api/games` to this service without rewriting the path.

| Method | Route | Body | Response |
|---|---|---|---|
| POST | `/api/games` | `{"whitePlayer":{"id":"u1","name":"Ana"},"blackPlayer":{"id":"u2","name":"Bob"}}` | 201 + game |
| GET | `/api/games/{id}` | | 200 + game |
| GET | `/api/games/{id}/moves` | | 200 + list of moves |
| POST | `/api/games/{id}/moves` | `{"from":"e2","to":"e4"}` | 200 + game |
| POST | `/api/games/{id}/resign` | | 200 + finished game |
| GET | `/health` | | 200 `{"status":"UP"}` |

### Authentication

The three `POST` routes need the token given by `authentication-service`, in the header `Authorization: Bearer <token>`. The `GET` routes are public, so anybody can watch a game.

- **The player is taken from the token**, never from the body, so nobody can move for somebody else. A `playerId` in the body is ignored.
- Creating a game requires being one of its two players.
- **The token is checked here, without calling authentication-service:** both services share `TOKEN_SECRET`, and `JwtTokenVerifier` checks the HS256 signature and the expiration. Moves need no extra request and keep working if authentication-service is down. In exchange, the secret has to be the same in both services, and whoever knows it could also sign tokens. With more services, signing with a private key and verifying with a public one (RS256) would avoid that.
- `BearerAuthentication` (HTTP adapter) finds out who is calling (401 if unknown), and the domain decides whether they may act in that game (403 if not).

**Breaking change from v1.x:** the `POST` routes did not need a token before, and `playerId` was sent in the body.

Example of a game (`board` includes every occupied square; it is shortened here):

```json
{
  "id": "79d6228e-fc06-4243-9bd3-756d8aa0e1d0",
  "whitePlayer": {"id": "u1", "name": "Ana"},
  "blackPlayer": {"id": "u2", "name": "Bob"},
  "status": "FINISHED",
  "turn": "WHITE",
  "result": {"outcome": "BLACK_WINS", "reason": "CHECKMATE"},
  "board": {"a1": "WHITE_ROOK", "e1": "WHITE_KING", "h4": "BLACK_QUEEN"},
  "moves": [
    {"number": 1, "color": "WHITE", "from": "f2", "to": "f3"},
    {"number": 2, "color": "BLACK", "from": "e7", "to": "e5"}
  ],
  "createdAt": "2026-12-09T12:00:00Z",
  "updatedAt": "2026-12-09T12:01:30Z"
}
```

- `status` is `IN_PROGRESS` or `FINISHED`.
- `result` only appears when the game has finished.
- `outcome` is `WHITE_WINS`, `BLACK_WINS` or `DRAW`.
- `reason` is `CHECKMATE`, `STALEMATE` or `RESIGNATION`.

### Errors

Every error returns `{"status": <code>, "message": "<reason>"}`. They are translated in a single place, `ErrorHandler`, through a map from exception type to code. Standard exceptions are used, with no custom classes:

| Code | When | Exception |
|---|---|---|
| 400 | A field is missing, the body is empty or the JSON is malformed | `NullPointerException`, `JsonParseException` |
| 401 | The token is missing, malformed, tampered with or expired | `UnauthorizedResponse` (Javalin) |
| 403 | The token belongs to somebody who does not play in that game | `SecurityException` |
| 404 | The game does not exist | `NoSuchElementException` |
| 409 | It is not your turn or the game has already finished | `IllegalStateException` |
| 422 | Invalid move, non-existent square or data that breaks the rules (e.g. a player against themselves) | `IllegalArgumentException` |
| 500 | Unexpected error, for example from the database | any other |

## Implemented rules and limits

Rules are checked in this order. Every rejected move states the reason.
1. The origin square holds a piece of the player who moves, and it is their turn.
2. The destination is not occupied by one of their own pieces.
3. The move matches the piece:
   - The pawn advances one square, or two from its starting rank if the path is clear, and captures diagonally forward.
   - The knight jumps in an L shape, so it ignores the pieces in between.
   - The bishop, rook and queen move along their directions and cannot jump over pieces.
   - The king moves one square.
4. The move does not leave the player's own king in check, which includes pinned pieces.

After each move:
- A pawn that reaches the last rank is **automatically promoted to a queen**.
- If the opponent has no legal move, the game ends: if they are in check it is **checkmate** (the player who moved wins), otherwise **stalemate** (draw).
- Resigning (`/resign`) gives the win to the opponent.

**Not implemented** (known limits): castling, en passant, choosing the promotion piece, threefold repetition, the 50-move rule, draw by agreement and clocks.

**Real time:** every change of a game is sent to `realtime-service` (see *Observer*), which pushes it to the browsers over WebSocket. Without it, the frontend checks the state with `GET /api/games/{id}` every second (polling).

## Persistence

If `DB_URL` is set, PostgreSQL is used through `JdbcGameRepository`. The schema is in `src/main/resources/db/V1__create_games.sql` and is applied on start-up with `CREATE TABLE IF NOT EXISTS`.

| Table | Columns |
|---|---|
| `games` | `id`, `white_id`, `white_name`, `black_id`, `black_name`, `status`, `outcome`, `end_reason`, `created_at`, `updated_at` |
| `moves` | `game_id` (FK to `games`, cascade delete), `ply` (move number), `from_square`, `to_square` |

The board is not stored. It is rebuilt by **replaying the moves** on the initial board, so there is a single source of truth. Since the state lives in the database and not in memory, several replicas of the service can run behind nginx.

If `DB_URL` is not set, the service uses `InMemoryGameRepository`. It is useful for development, but games are lost on restart.

## Configuration (environment variables)

| Variable | Default | Use |
|---|---|---|
| `PORT` | `8080` | HTTP port |
| `DB_URL` | (empty: in memory) | e.g. `jdbc:postgresql://game-db:5432/games` |
| `DB_USER` / `DB_PASSWORD` | empty | Database credentials. They never go in the code |
| `TOKEN_SECRET` | **required** | Key that checks the tokens: the same value as in authentication-service, at least 32 characters |
| `HISTORY_SERVICE_URL` | (empty: log only) | e.g. `http://history-service:8084`. When a game ends, `POST {url}/api/history/games` is sent with the game's JSON |
| `REALTIME_SERVICE_URL` | (empty: no live updates) | e.g. `http://realtime-service:8085`. After every change of a game, `POST {url}/notices` is sent |

Sending is asynchronous: the player does not wait for history-service. If it does not answer or answers 5xx, `HistoryServiceListener` tries again up to 6 times, waiting 1, 2, 4, 8 and 16 s (about half a minute, enough for a restart of history-service). Repeating is safe because history-service ignores a game it already has. A 4xx answer is not repeated. If every attempt fails, the error is logged and the game carries on: it is still in game-db, but it will not appear in the history (the retries live in memory, so they are also lost if game-service itself restarts meanwhile).

## Running

Requirements: JDK 26 and Maven 3.9. The service does not start without `TOKEN_SECRET`; in IntelliJ, set it in the run configuration.

```bash
mvn test                                   # tests + coverage report in target/site/jacoco
mvn package -DskipTests                    # builds target/game-service.jar
java -jar target/game-service.jar          # in memory, port 8080
```

With Docker (multi-stage: Maven + JDK 26 to build, JRE 26 Alpine to run):

```bash
docker build -t game-service .
docker run -p 8080:8080 -e DB_URL=jdbc:postgresql://host:5432/games -e DB_USER=... -e DB_PASSWORD=... -e TOKEN_SECRET=... game-service
```

In the full deployment, the root `docker-compose.yml` starts it together with its `game-db` database, behind nginx.

## Verification

There are 104 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- Model and the rules of each piece, with legal and illegal cases, blocking, captures, promotion, check, pinned pieces, fool's mate and stalemate.
- The use case with in-memory doubles. It checks that the listeners are notified only once, when a game ends by checkmate, stalemate or resignation, and that a failing or unsubscribed listener does not break the move.
- The observable: order of notification, unsubscribing, a failing listener that does not stop the others.
- DTO mapping.
- The HTTP API end to end on a random port, with every route and every error code.
- The JDBC adapter against H2 in PostgreSQL mode (tests only), including persistence after a restart.
- The history-service listener against a fake server: the JSON sent, retries after 5xx, no retry after 4xx, giving up after the last attempt.
- The second observer: creation, moves and the end reach `GameUpdatedListener`, only the end reaches `GameFinishedListener`, and a failing listener does not break the move. The realtime-service listener against a fake server: the notice sent, a 400 answer and a stopped service.
- Token verification: valid, expired, tampered, signed with another key or algorithm, and malformed.

Results:
- JaCoCo coverage: 96 % of lines and 98 % of branches. Only `Main` is left out.
- Highest cyclomatic complexity per method, measured with PMD: 3.
