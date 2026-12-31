# room-service

Microservice with the **rooms** of `chess-software`: it puts two players in touch through a short code. The host opens a room, shares its code and waits; when the rival joins, this service asks `game-service` to create the game (the host plays white) and stores its id in the room, so both players enter the same game.

It is the equivalent of *matches-service* in the class example: matchmaking, not game rules. It keeps the name the project statement uses ("rooms", "codes", "connect two users").

## Hexagonal architecture

```
software.ulpgc.chess.room
├── Main                              composition: picks adapters from the environment and starts
├── architecture                      standard Java only, knows no HTTP, database or tokens
│   ├── model                         Room, RoomCode, RoomStatus, Player
│   ├── domain                        RoomUseCase (use case), RoomUpdatedObservable (Observer)
│   ├── ports
│   │   ├── in                        RoomService
│   │   └── out                       RoomRepositoryPort, GameDirectoryPort, RoomCodeGenerator, TokenVerifier, RoomUpdatedListener
│   └── dtos                          RoomResponse, PlayerDto, ErrorResponse
└── infrastructure/adapters
    ├── http                          RoomHttpServer, RoomController, BearerAuthentication, ErrorHandler (Javalin + Gson)
    ├── persistence                   JdbcRoomRepository (PostgreSQL), InMemoryRoomRepository, Database, SchemaMigration
    ├── game                          HttpGameDirectory (client of game-service)
    ├── realtime                      RealtimeRoomListener (tells realtime-service)
    ├── codes                         RandomRoomCodes (SecureRandom)
    └── security                      JwtTokenVerifier (checks the tokens of authentication-service)
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- The rules of a room live in the `Room` record (`joinedBy`, `playing`, `closedBy`); the use case only coordinates the ports.
- The code generator is a port, so the tests choose the codes and can force collisions.

## HTTP contract

All routes return JSON. nginx forwards `/api/rooms` to this service without rewriting the path. Writes need `Authorization: Bearer <token>` (the token given by authentication-service); **the player is always taken from the token**, never from the body, so nobody can open, join or close a room in somebody else's name.

| Method | Route | Token | Response |
|---|---|---|---|
| POST | `/api/rooms` | yes | 201 + new room, with the caller as host |
| GET | `/api/rooms` | no | 200 + rooms waiting for a rival, newest first (at most 50) |
| GET | `/api/rooms/{code}` | no | 200 + room |
| POST | `/api/rooms/{code}/join` | yes | 200 + room `PLAYING` with its `gameId` |
| POST | `/api/rooms/{code}/close` | yes | 200 + room `CLOSED` |
| GET | `/health` | no | 200 `{"status":"UP"}` |

Codes are case-insensitive (`abc23` finds `ABC23`). Room:

```json
{
  "code": "K7QMX",
  "host": {"id": "4f6c2c8e-…", "name": "Ana"},
  "guest": {"id": "a1b2c3d4-…", "name": "Bob"},
  "status": "PLAYING",
  "gameId": "9e0f…",
  "createdAt": "2026-12-21T10:00:00Z"
}
```

`guest` and `gameId` are left out while the room is waiting.

### Life of a room

```
            open                join (game created)
  (none) ─────────► WAITING ───────────────────────► PLAYING
                      │
                      │ close (host only)
                      ▼
                    CLOSED
```

1. **Open:** a player can only have **one** room waiting at a time. A second `POST /api/rooms` answers **409** and its message names the room already open (the frontend takes the player back to it instead of creating another).
2. **Join:** 409 if the caller is the host or the room is no longer waiting. Otherwise the room is claimed (see *Concurrency*), and game-service creates the game with the guest's token (`POST /api/games`, host white, guest black). Then the room is stored as `PLAYING` with the `gameId`. The host, who polls `GET /api/rooms/{code}`, sees the `gameId` and enters the game.
3. If **game-service fails** or does not answer, the room goes back to `WAITING` and the answer is **502**, so another player (or the same one) can try again.
4. **Close:** only the host, and only while the room waits (403 / 409 otherwise).

### Errors

Every error returns `{"status": <code>, "message": "<reason>"}`, translated in one place (`ErrorHandler`) from standard Java exceptions:

| Code | When | Exception |
|---|---|---|
| 400 | Malformed code (not 5 characters of `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`) | `IllegalArgumentException` |
| 401 | Missing, tampered or expired token | `UnauthorizedResponse` (Javalin) |
| 403 | Closing a room of another player | `SecurityException` |
| 404 | The room does not exist | `NoSuchElementException` |
| 409 | Second waiting room of a host, joining your own room, room no longer waiting | `IllegalStateException` |
| 502 | game-service failed or does not answer | `UncheckedIOException` |
| 500 | Unexpected error (the message is not shown) | any other |

## Design decisions

- **Codes:** 5 characters from an alphabet without `I`, `O`, `0` and `1`, so they can be read aloud and typed without mistakes (32⁵ ≈ 33 million codes). They are random (`SecureRandom`), so a room cannot be guessed from another one; if a code is taken, another is drawn (up to 20 times).
- **Concurrency:** two guests joining at the same time cannot both win. Joining is a conditional update, `UPDATE rooms … WHERE code = ? AND status = 'WAITING'`: the database lets only one of them change the row, and the other gets 409. The test `jdbc_repository_lets_only_one_guest_in` launches 8 guests at once against the same room. The in-memory repository does the same with `ConcurrentHashMap.replace`.
- **The game is created before answering**, on behalf of the guest: room-service forwards the guest's token to game-service, which checks it like any other request. room-service does not need any privileges of its own.
- **Live updates (Observer):** when a room starts its game (`PLAYING`) or is closed (`CLOSED`), `RoomUseCase` calls `RoomUpdatedObservable.notifyRoomUpdated`. The only concrete observer, `RealtimeRoomListener`, posts `{"channel":"rooms","id":<code>,"event":"ROOM_UPDATED","data":<the room>}` to realtime-service, so the host who is waiting enters the game at once. It is asynchronous and not retried; a failing listener is logged and the join or close goes on. Opening a room is not notified: nobody is subscribed to a room that did not exist.
- **Tokens are checked locally** with the shared `TOKEN_SECRET` (HS256), like game-service, without calling authentication-service on each request.

## Persistence

If `DB_URL` is set, PostgreSQL is used through `JdbcRoomRepository`. The schema is in `src/main/resources/db/V1__create_rooms.sql` and is applied on start-up.

| Table | Columns |
|---|---|
| `rooms` | `code` (PK), `host_id`, `host_name`, `guest_id`, `guest_name`, `status`, `game_id`, `created_at`; index on `(status, created_at)` |

If `DB_URL` is not set, the service uses `InMemoryRoomRepository` (development only; data is lost on restart).

## Configuration (environment variables)

| Variable | Default | Use |
|---|---|---|
| `PORT` | `8083` | HTTP port |
| `DB_URL` | (empty: in memory) | e.g. `jdbc:postgresql://room-db:5432/rooms` |
| `DB_USER` / `DB_PASSWORD` | empty | Database credentials |
| `GAME_SERVICE_URL` | `http://localhost:8080` | Where game-service is |
| `REALTIME_SERVICE_URL` | (empty: no live updates) | e.g. `http://realtime-service:8085`; where the room changes are posted |
| `TOKEN_SECRET` | **required** | The same key authentication-service signs the tokens with |

## Running

Requirements: JDK 26 and Maven 3.9. To run it from IntelliJ, set `TOKEN_SECRET` in the run configuration.

```bash
mvn test                              # tests + coverage report in target/site/jacoco
mvn package -DskipTests               # builds target/room-service.jar
java -jar target/room-service.jar
```

In the full deployment, the root `docker-compose.yml` starts it with its own `room-db` database, after game-service, behind nginx.

## Verification

36 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- The model: valid and invalid codes, joining, joining your own room or a room in use, closing (host only, waiting only).
- The use case with in-memory doubles: free codes after collisions, giving up when every code is taken, one waiting room per host, the guest's token passed to game-service, game-service failing (the room keeps waiting), a guest arriving late, unknown and malformed codes.
- Both repositories (PostgreSQL through H2 in PostgreSQL mode), including 8 guests joining the same room at the same time.
- The game-service client against a fake game-service (Javalin on a random port): body and token sent, an error answer and an unreachable service.
- Tokens: valid, expired, signed with another key, `alg: none`, malformed, short secret.
- The Observer: the listeners hear the game start and the room close (not the opening), and a failing listener does not stop the game. The realtime-service listener against a fake server: notice sent, 400 answer, stopped service.
- The HTTP API end to end with every route and the codes 400, 401, 403, 404, 409 and 502.

JaCoCo coverage: 94 % of lines (only `Main` is left out). Highest cyclomatic complexity per method, measured with PMD: 3.
