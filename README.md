# chess-software

[![CI](https://github.com/Shadowdark80/chess-software/actions/workflows/ci.yml/badge.svg)](https://github.com/Shadowdark80/chess-software/actions/workflows/ci.yml)

A system of rooms to play chess between two people: project for Software Engineering II (ULPGC). It is a microservice-oriented application, with separate frontend and backend and hexagonal architecture in both.

**Goal:** one player opens a room and gets a short code, another player joins with that code, and both play the game on a board in their browsers. Every move is validated and stored by the backend, finished games are kept in a history where they can be replayed, and anyone can watch a game live.

| Part | Folder | Documentation |
|---|---|---|
| Frontend (React + Vite) | `frontend/` | [frontend/README.md](frontend/README.md) |
| game-service: game logic (Java 26 + Javalin + PostgreSQL) | `backend/game-service/` | [backend/game-service/README.md](backend/game-service/README.md) |
| player-service: player profiles (Java 26 + Javalin + PostgreSQL) | `backend/player-service/` | [backend/player-service/README.md](backend/player-service/README.md) |
| authentication-service: credentials, login and tokens (Java 26 + Javalin + PostgreSQL) | `backend/authentication-service/` | [backend/authentication-service/README.md](backend/authentication-service/README.md) |
| room-service: rooms with a shareable code (Java 26 + Javalin + PostgreSQL) | `backend/room-service/` | [backend/room-service/README.md](backend/room-service/README.md) |
| history-service: finished games and their replay (Java 26 + Javalin + PostgreSQL) | `backend/history-service/` | [backend/history-service/README.md](backend/history-service/README.md) |
| realtime-service: live updates over WebSocket (Java 26 + Javalin, no database) | `backend/realtime-service/` | [backend/realtime-service/README.md](backend/realtime-service/README.md) |
| Gateway and load balancing | `nginx/nginx.conf` | this README |

```
browser ──► nginx :80 ──┬─► frontend (nginx serving the static files)
                        ├─► /api/rooms ───► room-service ──────────────► room-db (PostgreSQL)
                        │                         │ creates the game when the rival joins
                        │                         ▼
                        ├─► /api/games ───► game-service (N replicas) ─► game-db (PostgreSQL)
                        │                         │ sends each finished game (internal network only)
                        │                         ▼
                        ├─► /api/history ─► history-service ───────────► history-db (PostgreSQL)
                        │   (GET only)
                        ├─► /ws ──────────► realtime-service (memory only)
                        │   (WebSocket)           ▲ POST /notices: every change of a game (game-service)
                        │                         │ and of a room (room-service), internal network only
                        ├─► /api/players ─► player-service ────────────► player-db (PostgreSQL)
                        │                         ▲
                        │                         │ creates the profile
                        └─► /api/auth ────► authentication-service ─────► auth-db (PostgreSQL)
```

## Screenshots

Taken from the application running with Docker Compose, with test accounts. The interface is in Spanish.

| Home: open a room or join one with its code | The room created, with the code to share |
|---|---|
| ![Home page with the list of rooms waiting for a rival](docs/screenshots/home-rooms.png) | ![Room created with its five-letter code](docs/screenshots/room-code.png) |

| A spectator watching a game live ("En directo") | An invalid move rejected by game-service |
|---|---|
| ![Spectator view of a game with the live indicator](docs/screenshots/live-spectator.png) | ![Board with the message "Invalid move a7-a4: That piece cannot move that way."](docs/screenshots/invalid-move.png) |

| History of finished games (history-service) | Replay of a finished game, move by move |
|---|---|
| ![List of finished games with their result](docs/screenshots/history.png) | ![Replay of a game that ended in checkmate](docs/screenshots/replay.png) |

Without realtime-service the game still works and the page says it is asking every second ("Sin conexión en directo: se actualiza cada segundo"):

![Game page with the live connection lost](docs/screenshots/live-fallback-polling.png)

## Microservices

Each microservice has one responsibility and its own database; they only share data through their APIs. The split follows the example given in class, adapted to the project statement:

| Module | Responsibility | Database | nginx route | Class example | Status |
|---|---|---|---|---|---|
| `game-service` | Game rules: moves, turns, check, checkmate, stalemate, resignation | `game-db` | `/api/games` | game-service | Done (v1.0.0) |
| `player-service` | Public player profile: unique username (no passwords) | `player-db` | `/api/players` | player-service | Done |
| `authentication-service` | Credentials (hashed passwords), login and tokens | `auth-db` | `/api/auth` | authentication-service | Done |
| `room-service` | Putting players in touch: rooms with a shareable code | `room-db` | `/api/rooms` | ≈ matches-service (matchmaking) | Done |
| `history-service` | Persistent record of finished games and replay | `history-db` | `/api/history` | ≈ register-service (game records) | Done |
| `realtime-service` | Live updates over WebSocket for players and spectators | none (connections in memory) | `/ws` | — (own idea, optional in the plan) | Done |

`room-service` keeps the name of what the statement asks for ("rooms", "codes", "connect two users"), and `history-service` the name of its data ("game history"); the table shows their equivalent in the class example.

## API overview

| Service | Method and route | Purpose |
|---|---|---|
| game-service | `POST /api/games` | Create a game with both players (needs a token) |
| game-service | `GET /api/games/{id}`, `GET /api/games/{id}/moves` | Game state and moves |
| game-service | `POST /api/games/{id}/moves`, `POST /api/games/{id}/resign` | Play a move, resign (need a token) |
| player-service | `POST /api/players` | Register a player (`{"username":"Ana"}`) |
| player-service | `GET /api/players/{id}`, `GET /api/players?username=ana` | Find a player |
| authentication-service | `POST /api/auth/register` | Create an account (`{"username":"Ana","password":"..."}`); it also creates the player profile |
| authentication-service | `POST /api/auth/login` | Log in and get a token |
| authentication-service | `GET /api/auth/me` with `Authorization: Bearer <token>` | Who the token belongs to |
| room-service | `POST /api/rooms` | Open a room with a 5-character code (needs a token) |
| room-service | `GET /api/rooms`, `GET /api/rooms/{code}` | Rooms waiting for a rival, one room |
| room-service | `POST /api/rooms/{code}/join`, `POST /api/rooms/{code}/close` | Join (creates the game in game-service) or close a room (need a token) |
| history-service | `GET /api/history/games?playerId={id}` | Finished games, most recent first (of one player, or of everybody) |
| history-service | `GET /api/history/games/{id}` | One finished game with its moves, to replay it |
| history-service | `POST /api/history/games` | Archive a finished game. **Internal:** only game-service calls it, through the Docker network; nginx answers 403 to it |
| realtime-service | `WS /ws/games/{id}`, `WS /ws/rooms/{code}` | Receive every change of a game or a room as it happens (public, like the GETs: spectators can watch) |
| realtime-service | `POST /notices` | Publish a change. **Internal:** only game-service and room-service call it; it is not under `/ws` or `/api`, so nginx does not route it |

The frontend logs in through authentication-service and sends the token in `Authorization: Bearer <token>`. game-service and room-service check its signature with the shared `TOKEN_SECRET` and take the player from it, so nobody can move, open or join a room for somebody else.

Every error returns `{"status": <code>, "message": "<reason>"}`. The full contract of each service is in its own README.

### Events between services

When a game ends (checkmate, stalemate or resignation), game-service notifies its observers (**Observer** pattern: `GameFinishedObservable` and `GameFinishedListener`, explained in the [game-service README](backend/game-service/README.md)). One of them sends the game to history-service with `POST http://history-service:8084/api/history/games`, the same JSON as `GET /api/games/{id}`. It is asynchronous and it retries for about half a minute if history-service does not answer; history-service ignores a game it already has, so a repeated message does no harm.

Every change of a game (creation, each move, the end) goes to a second observer, `GameUpdatedListener`, and room-service has the same pattern for rooms (`RoomUpdatedListener`, when the game starts or the room closes). Their listeners post the change to realtime-service (`POST http://realtime-service:8085/notices`), which sends it to every browser subscribed to that game or room:

```text
{"channel": "games", "id": "3f2a…", "event": "GAME_UPDATED", "data": { /* the game, as GET /api/games/{id} returns it */ }}
```

These notices are asynchronous and are not retried: a late notice is worthless, because the browser asks game-service for the current state every time it (re)connects. If realtime-service is down, playing still works and the browser goes back to asking every second. Notices may arrive out of order, so the browser keeps the copy of the game with more moves (a finished game counts as newer than the same position in progress).

## How players meet: rooms with a code

1. A player logs in and opens a room (`POST /api/rooms`). room-service gives it a **5-character code** from an alphabet without `I`, `O`, `0` and `1`, so it can be read aloud or typed without mistakes. A player can only have one room waiting at a time.
2. The code can be shared, and the room also appears in the list of rooms waiting for a rival on the home page (`GET /api/rooms`).
3. The rival joins with the code (`POST /api/rooms/{code}/join`). room-service claims the room with a conditional update (only one guest can win it) and asks game-service to create the game: host with white, guest with black.
4. The host's page hears that the room is now `PLAYING` (live through realtime-service, or by asking again if it is not available) and both enter the same game.

Errors are explicit: an unknown code gives 404, joining your own room or a room that is no longer waiting gives 409, and if game-service cannot create the game the room goes back to waiting and the answer is 502.

## Own idea: live games and spectator mode

**What it is.** Every change of a game (each move, the end) and of a room (the game starting, the room closing) reaches the browsers at once over WebSocket, through a dedicated microservice, `realtime-service`. Anyone logged in who opens a game they do not play, at `#/game/{id}`, becomes a **spectator**: they see the board, the moves and the result as they happen, but they cannot move.

**Where it is seen in the software.**
- On the game page, the indicator **"En directo"** (green) when the live connection is open; the rival's move appears without reloading.
- The spectator sees "Juegan las blancas / negras · Estás mirando la partida." instead of "Tu turno" (screenshot above).
- The host of a room enters the game as soon as the rival joins.
- If realtime-service stops, the indicator changes to "Sin conexión en directo: se actualiza cada segundo", the page asks game-service every second, and it reconnects by itself when the service is back.

**How it is built.**
- *Observer pattern across the network.* In realtime-service, `BroadcastUseCase` is the observable: it keeps the subscribers of each channel (`games/{id}`, `rooms/{code}`) and notifies all of them. `Subscriber` is the observer interface (an output port) and `WebSocketSubscriber` the concrete observer, one per open browser tab. A closed or failing connection is removed without affecting the others.
- *Producers.* game-service and room-service notify their own observers (`GameUpdatedListener`, `RoomUpdatedListener`), and the adapters `RealtimeServiceListener` and `RealtimeRoomListener` post the change to realtime-service. The use cases do not know that realtime-service exists (dependency inversion), and adding it did not change the listener that feeds history-service (open/closed).
- *Separate interfaces.* "Game finished" (for history-service) and "game updated" (for realtime-service) are two different listener interfaces, so neither adapter implements a method it does not use (interface segregation).
- *Frontend.* The `LiveUpdatesPort` port, with `WebSocketLiveAdapter` (reconnects after 0.5, 1, 2, 4 and then every 8 seconds) and `NoLiveUpdatesAdapter` for the demo mode; the hook `useLiveUpdates` only turns polling on while there is no live connection.
- *Security.* Subscribing is public, like the `GET` routes. Publishing (`POST /notices`) is internal: nginx does not route it, and on `/ws` it only lets `GET` through (anything else gets 403).

**Why it fits and why it improves the work.** The statement proposes "modo espectador" as an own idea and asks for "comunicación bidireccional" as an option. Without it, the only way to see the rival's move was asking the server every second. With it, a move reaches the other browsers in milliseconds, the server answers far fewer requests while a game is open, and a third person can follow the game. It also shows a decision of architecture: an event-driven microservice that receives notices instead of being asked, with the fallback to polling so that the game never depends on it.

**Complement: replay of finished games.** Consulting the history is a requirement; replaying a game is the extra. history-service keeps every finished game with its moves in order, and the replay page (`ReplayPage`) rebuilds the board move by move: first, previous, next and last buttons, a slider, the arrow keys and "Girar tablero" to see it from the other side.

## Hexagonal architecture

### Backend

Every microservice has the same structure, under `software.ulpgc.chess.<service>`:

```
Main                      composition root: reads the environment, picks the adapters and injects them
architecture/             plain Java, it does not import anything from infrastructure
├── model/                the domain: Game, Board, Move, Piece, GameResult, Player...
├── domain/               use cases and domain services: GameUseCase, MoveValidator, KingSafety, GameReferee...
├── ports/in/             what the outside can ask: GameService
├── ports/out/            what the use case needs: GameRepositoryPort, TokenVerifier, GameFinishedListener, GameUpdatedListener
└── dtos/                 the JSON of the API (GameResponse, MoveRequest...), separate from the model
infrastructure/adapters/
├── http/                 input adapter: GameHttpServer, GameController, ErrorHandler (Javalin)
├── persistence/          output adapter: JdbcGameRepository (PostgreSQL) and InMemoryGameRepository
├── security/             output adapter: JwtTokenVerifier
├── history/              output adapters: HistoryServiceListener, LoggingGameFinishedListener
└── realtime/             output adapter: RealtimeServiceListener
```

(Example: game-service.) The dependencies always point inwards: the use cases only know the ports, so neither Javalin nor JDBC appears in them. The ports of the other services:

| Service | Input port | Output ports |
|---|---|---|
| game-service | `GameService` | `GameRepositoryPort`, `TokenVerifier`, `GameFinishedListener`, `GameUpdatedListener` |
| player-service | `PlayerService` | `PlayerRepositoryPort` |
| authentication-service | `AuthenticationService` | `CredentialRepositoryPort`, `PasswordHasher`, `TokenIssuer`, `PlayerDirectoryPort` |
| room-service | `RoomService` | `RoomRepositoryPort`, `GameDirectoryPort`, `RoomCodeGenerator`, `TokenVerifier`, `RoomUpdatedListener` |
| history-service | `HistoryService` | `FinishedGameRepositoryPort` |
| realtime-service | `BroadcastService` | `Subscriber` |

**Replacing an adapter by a double.** Each repository port has an in-memory implementation next to the PostgreSQL one, and `Main` picks it when `DB_URL` is not set. The tests build the use cases with those doubles and with lambdas as listeners (for example `GameUseCaseTest` and `GameUpdatedObservableTest`), without touching the use case.

### Frontend (light hexagonal)

```
frontend/src/
├── architecture/
│   ├── domain/           pure functions: board.js, notation.js, status.js, progress.js, username.js, password.js
│   ├── application/      use cases: createGameUseCases, createRoomUseCases, createPlayerUseCases, createHistoryUseCases
│   └── ports/            GameServicePort, RoomServicePort, PlayerIdentityPort, HistoryPort, LiveUpdatesPort
├── infrastructure/adapters/
│   ├── http/             GameHttpAdapter, RoomHttpAdapter, AuthenticationHttpAdapter, HistoryHttpAdapter
│   ├── websocket/        WebSocketLiveAdapter
│   ├── mock/             MockGameAdapter, NoLiveUpdatesAdapter (demo mode and tests)
│   └── local/            LocalRoomAdapter, LocalHistoryAdapter, SessionPlayerAdapter (demo mode)
├── ui/                   input adapter: React pages, components (Board, MoveList...) and hooks
└── main.jsx              composition root: VITE_USE_MOCK=true chooses the mock adapters, otherwise HTTP and WebSocket
```

The pages never build a request: they call the use cases, which only talk to the ports. The communication adapter can be replaced by a mock without changing a use case, which is what the demo mode and `application.test.js` do. More detail in the [frontend README](frontend/README.md).

## Data model

Each service owns its tables, and they only refer to each other by id (no foreign keys across databases). The schemas are the SQL scripts in `src/main/resources/db/` of each service, applied on start-up.

| Service and database | Table | Columns |
|---|---|---|
| player-service (`player-db`) | `players` | `id` (UUID, PK), `username`, `username_lower` (unique, so usernames are case-insensitive), `created_at` |
| authentication-service (`auth-db`) | `credentials` | `player_id` (UUID, PK, the id of the profile in player-service), `username`, `username_lower` (unique), `password_hash` (PBKDF2, never the password), `created_at` |
| room-service (`room-db`) | `rooms` | `code` (5 characters, PK), `host_id`, `host_name`, `guest_id`, `guest_name`, `status` (`WAITING`, `PLAYING`, `CLOSED`), `game_id`, `created_at` |
| game-service (`game-db`) | `games` | `id` (PK), `white_id`, `white_name`, `black_id`, `black_name`, `status` (`IN_PROGRESS`, `FINISHED`), `outcome` (`WHITE_WINS`, `BLACK_WINS`, `DRAW`), `end_reason` (`CHECKMATE`, `STALEMATE`, `RESIGNATION`), `created_at`, `updated_at` |
| game-service (`game-db`) | `moves` | `game_id` (FK to `games`), `ply` (move number), `from_square`, `to_square`; PK (`game_id`, `ply`) |
| history-service (`history-db`) | `finished_games` | `id` (PK, the id of the game), players' ids and names, `outcome`, `reason`, `started_at`, `finished_at`, `archived_at` |
| history-service (`history-db`) | `finished_game_moves` | `game_id` (FK), `move_number`, `from_square`, `to_square`; PK (`game_id`, `move_number`) |
| realtime-service | — | no database: the open connections live in memory |

- **Users** are the `players` profile plus their `credentials`, with the same id.
- **Moves** are stored as origin and destination squares in order. The board is not stored: it is rebuilt by replaying the moves, so there is only one source of truth.
- A room keeps the `game_id` of its game, and a game keeps the ids and names of its players: names are copied so that a game can be shown without asking player-service.
- history-service keeps a deliberate read copy of finished games, so that consulting and replaying them does not load game-service.

## Running with Docker

This is the recommended way: you do not need to install Java, Maven, Node.js or PostgreSQL, because each container brings its own.

### Requirements

[Docker Desktop](https://www.docker.com/products/docker-desktop) with WSL 2 on Windows, or Docker Engine with the Compose plugin.

To build or run the parts without Docker: **JDK 26** and Maven for the microservices (each `pom.xml` compiles with `maven.compiler.release` 26; main libraries: Javalin, Gson, the PostgreSQL JDBC driver, JUnit 5 and JaCoCo), and **Node.js 20 or later** for the frontend (React and Vite; tests with Vitest).

### Start

```bash
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
# edit .env: set your own database passwords and a random TOKEN_SECRET (32+ characters)
docker compose up --build -d
```

Open **http://localhost** and create an account. To play against yourself, open a second tab (each tab keeps its own session), create another account and join the room with its code.

| Service | What it is | Port on your computer |
|---|---|---|
| `nginx` | Single entry point: `/` goes to the frontend, `/api/games` to game-service, `/api/players` to player-service, `/api/auth` to authentication-service, `/api/rooms` to room-service, `/api/history` (GET only) to history-service and `/ws` (WebSocket) to realtime-service | `NGINX_PORT` (80) |
| `frontend` | The built React application | none (internal network only) |
| `game-service` | Games microservice | none |
| `game-db` | game-service's own PostgreSQL, with the `game-db-data` volume | none |
| `player-service` | Players microservice | none |
| `player-db` | player-service's own PostgreSQL, with the `player-db-data` volume | none |
| `authentication-service` | Accounts and tokens microservice | none |
| `auth-db` | authentication-service's own PostgreSQL, with the `auth-db-data` volume | none |
| `room-service` | Rooms microservice | none |
| `room-db` | room-service's own PostgreSQL, with the `room-db-data` volume | none |
| `history-service` | History microservice | none |
| `history-db` | history-service's own PostgreSQL, with the `history-db-data` volume | none |
| `realtime-service` | Live updates microservice (WebSocket); no database | none |

Only nginx publishes a port. Everything else talks over the internal `chess` network, using each service name as host.

### Several replicas (load balancing)

```bash
docker compose up -d --scale game-service=3
```

nginx spreads the requests among the replicas in turns (*round robin*) and picks up new ones in about 10 seconds. Since games are stored in PostgreSQL and not in memory, any replica can serve any player. If a replica goes down, the others keep answering.

realtime-service is the exception: run **one** replica. Its WebSocket connections live in its memory, so with two replicas a notice posted to one of them would not reach the browsers connected to the other. `ip_hash` in nginx would not fix it (game-service would still post each notice to a single replica); it would need a shared channel between the replicas, such as Redis publish/subscribe. For a classroom project one replica handles far more connections than needed, so this was left out on purpose (YAGNI).

### Checking persistence

1. Play a few moves.
2. Restart the service:
   ```bash
   docker compose restart game-service
   ```
3. Reload the game in the browser: the moves are still there.

You can also look at the database directly:

```bash
docker compose exec game-db psql -U chess -d games -c "select id, status from games;"
```

### Logs, stopping and deleting the data

```bash
docker compose logs -f game-service   # logs of one service
docker compose down                   # stops everything, keeps the games (volume)
docker compose down -v                # stops everything and DELETES the database
```

After changing the code, run `docker compose up --build -d` again.

### Configuration (`.env`)

| Variable | Example | Use |
|---|---|---|
| `NGINX_PORT` | `80` | Port of your computer where the application opens. Change it if 80 is taken |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `games` / `chess` / … | game-service database |
| `PLAYER_DB_NAME` / `PLAYER_DB_USER` / `PLAYER_DB_PASSWORD` | `players` / `chess` / … | player-service database |
| `AUTH_DB_NAME` / `AUTH_DB_USER` / `AUTH_DB_PASSWORD` | `credentials` / `chess` / … | authentication-service database |
| `ROOM_DB_NAME` / `ROOM_DB_USER` / `ROOM_DB_PASSWORD` | `rooms` / `chess` / … | room-service database |
| `HISTORY_DB_NAME` / `HISTORY_DB_USER` / `HISTORY_DB_PASSWORD` | `history` / `chess` / … | history-service database |
| `TOKEN_SECRET` | 32+ random characters | Key that signs the tokens (authentication-service) and checks them (game-service, room-service). None of them starts without it |
| `TOKEN_TTL_MINUTES` | `120` | How long a token is valid |
| `HISTORY_SERVICE_URL` | `http://history-service:8084` | Where game-service sends the finished games. Empty: they are only written in its log |
| `REALTIME_SERVICE_URL` | `http://realtime-service:8085` | Where game-service and room-service post every change. Empty: no live updates, the browser asks every second |

The `.env` file is in `.gitignore`: credentials are never pushed to the repository.

## Verification

### Automated tests

| Part | Command (in its folder) | Tests |
|---|---|---|
| game-service | `mvn test` | 104 (rules of every piece, check, checkmate, stalemate, the use case with doubles, HTTP, JDBC) |
| player-service | `mvn test` | 21 |
| authentication-service | `mvn test` | 32 |
| room-service | `mvn test` | 36 (including 8 guests joining the same room at once) |
| history-service | `mvn test` | 14 |
| realtime-service | `mvn test` | 13 (with real WebSocket clients) |
| frontend | `npm test`, `npm run lint`, `npm run build` | 65 (domain, use cases with mock adapters, HTTP and WebSocket adapters) |

`mvn test` also writes the JaCoCo coverage report in `target/site/jacoco`. The CI workflow runs all of them on each push and then checks the whole system through nginx (see [CI/CD](#cicd)).

### Manual check from a clean copy

1. Clone the repository, create `.env` from `.env.example` and run `docker compose up --build -d --wait`.
2. Open **http://localhost** in two browsers (or two tabs: each tab keeps its own session) and create two accounts.
3. With the first one, open a room; with the second one, join it with the code. Both enter the same game.
4. Play a few moves: each one appears in the other browser with "En directo".
5. Open the same game (`#/game/{id}`) with a third account: it is shown as a spectator.
6. Try an invalid move: the board shows game-service's message (screenshot above).
7. Finish the game (checkmate or "Rendirse") and open **Historial**: the game is there and "Ver repetición" replays it.
8. Run `docker compose restart game-service` (or `docker compose down` and `up -d`, without `-v`) and reload: games, rooms and history are still there.
9. To see an adapter replaced by a double, start the frontend with `VITE_USE_MOCK=true` (see the [frontend README](frontend/README.md)): the same pages and use cases run with the mock adapters, without any backend.

### Error responses

Real answers of game-service to invalid requests (`POST /api/games/{id}/moves` after creating a game, and a `GET` of a game that does not exist):

| Request | Status | Body |
|---|---|---|
| White moves `e2` → `e5` (a pawn cannot advance three squares) | 422 | `{"status":422,"message":"Invalid move e2-e5: That piece cannot move that way."}` |
| Black moves while it is White's turn | 409 | `{"status":409,"message":"It is not your turn: WHITE must move."}` |
| Destination `e9` | 422 | `{"status":422,"message":"Invalid rank: 9. Must be between 1 and 8."}` |
| Body without `to` | 400 | `{"status":400,"message":"to is required."}` |
| No `Authorization` header | 401 | `{"status":401,"message":"Missing header Authorization: Bearer <token>."}` |
| Expired or forged token | 401 | `{"status":401,"message":"Invalid or expired token."}` |
| `GET /api/games/does-not-exist` | 404 | `{"status":404,"message":"Game does-not-exist does not exist."}` |

In the frontend, a 401 (the session expired) takes the player back to the login page, and a lost live connection is shown by the indicator on the game page.

## Known limitations

- **Chess rules.** Implemented: the moves of every piece, captures, turns, not leaving your own king in check (pins included), automatic promotion to a queen, checkmate, stalemate and resignation. **Not implemented:** castling, en passant, choosing the promotion piece, threefold repetition, the 50-move rule, draw by agreement and clocks. The full list is in the [game-service README](backend/game-service/README.md).
- **Who validates.** The backend (game-service) is the only judge of a move. The frontend shows the board and the move list but does not decide whether a move is legal: it sends it and shows the answer.
- **Abandoned games.** There are no clocks, so a game whose players leave stays `IN_PROGRESS` until somebody resigns.
- **Live updates.** realtime-service must run as **one** replica (see [Several replicas](#several-replicas-load-balancing)), and its notices are not retried. Neither breaks a game: the browser asks for the current state when it reconnects, or every second while it cannot.
- **History.** game-service retries for about half a minute if history-service does not answer. A game finished while history-service is down for longer is still in game-db, but it does not reach the history.
- **Concurrency.** Joining a room is safe: only one guest can claim it. Moves are validated and saved in one transaction, but a game is not locked between reading it and saving it, so if the same game receives two moves at the same moment (for example on two replicas), the last one saved wins.
- **Persistence.** Data lives in Docker volumes: `docker compose down -v` deletes it. Without `DB_URL` (development), a service keeps its data in memory and loses it on restart.
- **Sessions.** A token is valid until it expires (`TOKEN_TTL_MINUTES`, 120 by default); logging out removes it from the browser but does not revoke it in the server.

## CI/CD

Two GitHub Actions workflows, in `.github/workflows/`:

| Workflow | When it runs | What it does |
|---|---|---|
| `ci.yml` | On each push to `develop1` or `master`, and on pull requests to `master` | Tests the six microservices in parallel and saves their JaCoCo reports; runs ESLint, the tests and the build of the frontend; then starts the whole system with Docker Compose and checks it through nginx, including two players meeting in a room, a finished game reaching the history, an outside `POST` to the history being refused, a move reaching a WebSocket opened through nginx and the internal `POST /notices` being unreachable from outside |
| `release.yml` | When a tag like `v2.1.0` is pushed | Runs the same checks, publishes the Docker images in GitHub Container Registry with the version as their tag, and creates the GitHub release with the jars |

If any check fails, nothing is published. The text of a release comes from `.github/releases/<tag>.md` if that file exists (its first line, `# v2.2.0 – …`, is the title); otherwise GitHub generates it. Each image is pushed up to 4 times, because GitHub Container Registry sometimes refuses the first push of a new version and accepts it a moment later, and one image that fails does not cancel the others.

## Development without Docker

Each part can be run on its own; the steps are in its README. It is more convenient for development, because frontend changes show up instantly (requires Node.js) and game-service starts from IntelliJ (in memory if there is no `DB_URL`).
