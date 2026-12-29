# history-service

Microservice with the **history** of `chess-software`: the persistent record of finished games, to list them and replay them move by move. When a game ends, `game-service` sends it here; the frontend then asks this service for the games of the connected player and for the moves of one game.

It is the equivalent of *register-service* in the class example: a record of what happened, not game rules. It keeps the name of its data ("game history").

It is a **deliberate read copy** of the games of game-service: game-service keeps the games being played, history-service keeps the finished ones in a shape made for reading (most recent first, by player). It never calls game-service, so there are no dependency cycles: data only flows game-service → history-service.

## Hexagonal architecture

```
software.ulpgc.chess.history
├── Main                              composition: picks the repository from the environment and starts
├── architecture                      standard Java only, knows no HTTP or database
│   ├── model                         FinishedGame, Move, GameResult, Outcome, PieceColor, Player
│   ├── domain                        HistoryUseCase (use case)
│   ├── ports
│   │   ├── in                        HistoryService
│   │   └── out                       FinishedGameRepositoryPort
│   └── dtos                          ArchiveRequest, ArchivedGameResponse, PlayerDto, MoveDto, ResultDto, ErrorResponse
└── infrastructure/adapters
    ├── http                          HistoryHttpServer, HistoryController, ErrorHandler (Javalin + Gson)
    └── persistence                   JdbcFinishedGameRepository (PostgreSQL), InMemoryFinishedGameRepository, Database, SchemaMigration
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- The rules of an archived game live in the `FinishedGame` record: it must have a result (only finished games are archived), two different players, an end date that is not before the start, and moves numbered 1, 2, 3… in the order they were played. The colour of each move comes from its number (odd: white).
- `ArchiveRequest` reads the JSON exactly as game-service sends it (`GameResponse`) and ignores what history does not need (`board`, `turn`), so game-service did not have to change its format.

## HTTP contract

All routes return JSON. nginx forwards `/api/history` to this service without rewriting the path.

| Method | Route | From | Response |
|---|---|---|---|
| POST | `/api/history/games` | game-service only (internal network) | 201 + archived game; 200 + the stored game if it was already archived |
| GET | `/api/history/games?playerId={id}&limit={n}` | anyone | 200 + finished games, most recent first; `playerId` optional, `limit` 1–100 (20 by default) |
| GET | `/api/history/games/{id}` | anyone | 200 + archived game with its moves |
| GET | `/health` | Docker | 200 `{"status":"UP"}` |

Archived game:

```json
{
  "id": "9e0f…",
  "whitePlayer": {"id": "4f6c…", "name": "Ana"},
  "blackPlayer": {"id": "a1b2…", "name": "Bob"},
  "result": {"outcome": "BLACK_WINS", "reason": "CHECKMATE"},
  "moves": [
    {"number": 1, "color": "WHITE", "from": "f2", "to": "f3"},
    {"number": 2, "color": "BLACK", "from": "e7", "to": "e5"},
    {"number": 3, "color": "WHITE", "from": "g2", "to": "g4"},
    {"number": 4, "color": "BLACK", "from": "d8", "to": "h4"}
  ],
  "startedAt": "2026-12-26T10:00:00Z",
  "finishedAt": "2026-12-26T10:01:00Z"
}
```

The list returns the same objects, moves included, so a game can be replayed without a second request.

### Errors

Every error returns `{"status": <code>, "message": "<reason>"}`, translated in one place (`ErrorHandler`) from standard Java exceptions:

| Code | When | Exception |
|---|---|---|
| 400 | Missing body or field, malformed JSON or date, game not `FINISHED`, invalid square or move numbers, same player twice, limit out of 1–100 | `NullPointerException`, `JsonParseException`, `DateTimeException`, `IllegalArgumentException` |
| 404 | The game is not in the history | `NoSuchElementException` |
| 500 | Unexpected error (the message is not shown) | any other |

## Design decisions

- **Idempotent archive:** game-service may send the same game more than once (it retries when history-service does not answer). The game id is the primary key and the insert is `INSERT … ON CONFLICT DO NOTHING`: repeating it neither duplicates nor overwrites the stored game, and the answer is 200 instead of 201. Two copies arriving at the same time are also safe, because the database decides.
- **The POST has no token, so it is not public.** It is only called by game-service through Docker's internal network (`http://history-service:8084`). The service publishes no port, and nginx only lets `GET` (and `HEAD`) through on `/api/history`: anything else gets **403** (`limit_except GET { deny all; }`). This keeps history-service simple (it does not need `TOKEN_SECRET`) and nobody outside can forge a game.
- **Reading is public**, like the list of rooms: a finished game reveals nothing secret, and anybody can replay it.
- **Asynchronous by design:** game-service does not wait for history-service before answering the last move. A game therefore appears in the history a moment after it ends; the frontend asks again for a few seconds when a replay is opened right away.
- **Its own copy of the names:** the names of the players are stored with the game, as they were when it was played. history-service never asks player-service, and a finished game does not change later.

## Persistence

If `DB_URL` is set, PostgreSQL is used through `JdbcFinishedGameRepository`. The schema is in `src/main/resources/db/V1__create_finished_games.sql` and is applied on start-up.

| Table | Columns |
|---|---|
| `finished_games` | `id` (PK), `white_id`, `white_name`, `black_id`, `black_name`, `outcome`, `reason`, `started_at`, `finished_at`, `archived_at` (when it arrived, for traceability); indexes on `finished_at`, `(white_id, finished_at)` and `(black_id, finished_at)` |
| `finished_game_moves` | `game_id` (FK to `finished_games`), `move_number`, `from_square`, `to_square`; PK `(game_id, move_number)` |

A game and its moves are written in one transaction. Reading a list takes two queries whatever its size: the games, and then the moves of all of them with `game_id IN (…)`, so there is no query per game.

If `DB_URL` is not set, the service uses `InMemoryFinishedGameRepository` (development only; data is lost on restart).

## Configuration (environment variables)

| Variable | Default | Use |
|---|---|---|
| `PORT` | `8084` | HTTP port |
| `DB_URL` | (empty: in memory) | e.g. `jdbc:postgresql://history-db:5432/history` |
| `DB_USER` / `DB_PASSWORD` | empty | Database credentials |

game-service finds this service through its own variable `HISTORY_SERVICE_URL`.

## Running

Requirements: JDK 26 and Maven 3.9.

```bash
mvn test                              # tests + coverage report in target/site/jacoco
mvn package -DskipTests               # builds target/history-service.jar
java -jar target/history-service.jar
```

To try it with game-service outside Docker, start game-service with `HISTORY_SERVICE_URL=http://localhost:8084`.

In the full deployment, the root `docker-compose.yml` starts it with its own `history-db` database, behind nginx.

## Verification

14 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- The model: moves in order and their colours, games without result, with the same player twice, ending before they start or with moves out of order, invalid squares and results.
- The use case with an in-memory repository: archiving the same game twice (and a different game with the same id) keeps the first one, most recent first, filter by player, limits, unknown games.
- Both repositories (PostgreSQL through H2 in PostgreSQL mode), including that the games are still there when the repository is created again, as after a restart.
- The HTTP API end to end with the real JSON of game-service: 201 then 200 for the same game, the moves of a game, the filter by player, and the codes 400, 404 and 500.

JaCoCo coverage: 95 % of lines and 94 % of branches (only `Main` and an I/O error branch are left out). Highest cyclomatic complexity per method, measured with PMD: 3.
