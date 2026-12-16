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
│   ├── domain                        GameUseCase (use case), MoveValidator, GameReferee,
│   │                                 KingSafety, PieceMovements, PawnMovement, MovementRule
│   ├── ports
│   │   ├── in                        GameService
│   │   └── out                       GameRepositoryPort, GameFinishedPublisher
│   └── dtos                          CreateGameRequest, MoveRequest, ResignRequest,
│                                     GameResponse, MoveDto, PlayerDto, ErrorResponse
└── infrastructure/adapters
    ├── http                          GameHttpServer, GameController, ErrorHandler (Javalin + Gson)
    ├── persistence                   JdbcGameRepository (PostgreSQL), InMemoryGameRepository,
    │                                 Database, SchemaMigration, JdbcGameReader, JdbcGameWriter
    └── history                       HttpGameFinishedPublisher, LoggingGameFinishedPublisher
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- `GameUseCase` only knows the ports, so any adapter can be replaced by a test double. The tests use `InMemoryGameRepository` and a publisher that is a lambda.
- **Strategy and OCP:** each piece type has its `MovementRule` in a `Map<PieceType, MovementRule>`. Adding a rule does not require touching a `switch`.
- **Immutability:** `Game` and `Board` are records. Each move returns a new game.

## HTTP contract

All routes accept and return JSON. nginx forwards `/api/games` to this service without rewriting the path.

| Method | Route | Body | Response |
|---|---|---|---|
| POST | `/api/games` | `{"whitePlayer":{"id":"u1","name":"Ana"},"blackPlayer":{"id":"u2","name":"Bob"}}` | 201 + game |
| GET | `/api/games/{id}` | | 200 + game |
| GET | `/api/games/{id}/moves` | | 200 + list of moves |
| POST | `/api/games/{id}/moves` | `{"playerId":"u1","from":"e2","to":"e4"}` | 200 + game |
| POST | `/api/games/{id}/resign` | `{"playerId":"u1"}` | 200 + finished game |
| GET | `/health` | | 200 `{"status":"UP"}` |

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

Every error returns `{"status": <code>, "message": "<reason>"}`. They are translated in a single place, `ErrorHandler`, through a map from exception type to code. Standard Java exceptions are used, with no custom classes:

| Code | When | Exception |
|---|---|---|
| 400 | A field is missing, the body is empty or the JSON is malformed | `NullPointerException`, `JsonParseException` |
| 404 | The game does not exist | `NoSuchElementException` |
| 409 | It is not your turn, the game has already finished or the player is not in the game | `IllegalStateException` |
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

**Real time:** the service does not push notifications. Until `realtime-service` exists, the frontend checks the state with `GET /api/games/{id}` (polling).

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
| `HISTORY_SERVICE_URL` | (empty: log only) | e.g. `http://history-service:8080`. When a game ends, `POST {url}/api/history/games` is sent with the game's JSON |

If `history-service` does not answer, the error is logged and the game carries on. Sending is asynchronous.

## Running

Requirements: JDK 26 and Maven 3.9.

```bash
mvn test                                   # tests + coverage report in target/site/jacoco
mvn package -DskipTests                    # builds target/game-service.jar
java -jar target/game-service.jar          # in memory, port 8080
```

With Docker (multi-stage: Maven + JDK 26 to build, JRE 26 Alpine to run):

```bash
docker build -t game-service .
docker run -p 8080:8080 -e DB_URL=jdbc:postgresql://host:5432/games -e DB_USER=... -e DB_PASSWORD=... game-service
```

In the full deployment, the root `docker-compose.yml` starts it together with its `game-db` database, behind nginx.

## Verification

There are 84 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- Model and the rules of each piece, with legal and illegal cases, blocking, captures, promotion, check, pinned pieces, fool's mate and stalemate.
- The use case with in-memory doubles. It checks that the publisher is called only once when a game ends.
- DTO mapping.
- The HTTP API end to end on a random port, with every route and every error code.
- The JDBC adapter against H2 in PostgreSQL mode (tests only), including persistence after a restart.
- The HTTP publisher against a fake server.

Results:
- JaCoCo coverage: 96 % of lines and 98 % of branches. Only `Main` is left out.
- Highest cyclomatic complexity per method, measured with PMD: 3.
