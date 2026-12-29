# chess-software

[![CI](https://github.com/Shadowdark80/chess-software/actions/workflows/ci.yml/badge.svg)](https://github.com/Shadowdark80/chess-software/actions/workflows/ci.yml)

A system of rooms to play chess between two people: project for Software Engineering II (ULPGC). It is a microservice-oriented application, with separate frontend and backend and hexagonal architecture in both.

| Part | Folder | Documentation |
|---|---|---|
| Frontend (React + Vite) | `frontend/` | [frontend/README.md](frontend/README.md) |
| game-service: game logic (Java 26 + Javalin + PostgreSQL) | `backend/game-service/` | [backend/game-service/README.md](backend/game-service/README.md) |
| player-service: player profiles (Java 26 + Javalin + PostgreSQL) | `backend/player-service/` | [backend/player-service/README.md](backend/player-service/README.md) |
| authentication-service: credentials, login and tokens (Java 26 + Javalin + PostgreSQL) | `backend/authentication-service/` | [backend/authentication-service/README.md](backend/authentication-service/README.md) |
| room-service: rooms with a shareable code (Java 26 + Javalin + PostgreSQL) | `backend/room-service/` | [backend/room-service/README.md](backend/room-service/README.md) |
| history-service: finished games and their replay (Java 26 + Javalin + PostgreSQL) | `backend/history-service/` | [backend/history-service/README.md](backend/history-service/README.md) |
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
                        ├─► /api/players ─► player-service ────────────► player-db (PostgreSQL)
                        │                         ▲
                        │                         │ creates the profile
                        └─► /api/auth ────► authentication-service ─────► auth-db (PostgreSQL)
```

## Microservices

Each microservice has one responsibility and its own database; they only share data through their APIs. The split follows the example given in class, adapted to the project statement:

| Module | Responsibility | Database | nginx route | Class example | Status |
|---|---|---|---|---|---|
| `game-service` | Game rules: moves, turns, check, checkmate, stalemate, resignation | `game-db` | `/api/games` | game-service | Done (v1.0.0) |
| `player-service` | Public player profile: unique username (no passwords) | `player-db` | `/api/players` | player-service | Done |
| `authentication-service` | Credentials (hashed passwords), login and tokens | `auth-db` | `/api/auth` | authentication-service | Done |
| `room-service` | Putting players in touch: rooms with a shareable code | `room-db` | `/api/rooms` | ≈ matches-service (matchmaking) | Done |
| `history-service` | Persistent record of finished games and replay | `history-db` | `/api/history` | ≈ register-service (game records) | Done |
| `realtime-service` | WebSocket notifications (optional) | none | `/ws` | — | Optional, later |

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

The frontend logs in through authentication-service and sends the token in `Authorization: Bearer <token>`. game-service and room-service check its signature with the shared `TOKEN_SECRET` and take the player from it, so nobody can move, open or join a room for somebody else.

Every error returns `{"status": <code>, "message": "<reason>"}`. The full contract of each service is in its own README.

### Events between services

When a game ends (checkmate, stalemate or resignation), game-service notifies its observers (**Observer** pattern: `GameFinishedObservable` and `GameFinishedListener`, explained in the [game-service README](backend/game-service/README.md)). One of them sends the game to history-service with `POST http://history-service:8084/api/history/games`, the same JSON as `GET /api/games/{id}`. It is asynchronous and it retries for about half a minute if history-service does not answer; history-service ignores a game it already has, so a repeated message does no harm.

## Running with Docker

This is the recommended way: you do not need to install Java, Maven, Node.js or PostgreSQL, because each container brings its own.

### Requirements

[Docker Desktop](https://www.docker.com/products/docker-desktop) with WSL 2 on Windows, or Docker Engine with the Compose plugin.

### Start

```bash
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
# edit .env: set your own database passwords and a random TOKEN_SECRET (32+ characters)
docker compose up --build -d
```

Open **http://localhost** and create an account. To play against yourself, open a second tab (each tab keeps its own session), create another account and join the room with its code.

| Service | What it is | Port on your computer |
|---|---|---|
| `nginx` | Single entry point: `/` goes to the frontend, `/api/games` to game-service, `/api/players` to player-service, `/api/auth` to authentication-service, `/api/rooms` to room-service and `/api/history` (GET only) to history-service | `NGINX_PORT` (80) |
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

Only nginx publishes a port. Everything else talks over the internal `chess` network, using each service name as host.

### Several replicas (load balancing)

```bash
docker compose up -d --scale game-service=3
```

nginx spreads the requests among the replicas in turns (*round robin*) and picks up new ones in about 10 seconds. Since games are stored in PostgreSQL and not in memory, any replica can serve any player. If a replica goes down, the others keep answering.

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

The `.env` file is in `.gitignore`: credentials are never pushed to the repository.

## CI/CD

Two GitHub Actions workflows, in `.github/workflows/`:

| Workflow | When it runs | What it does |
|---|---|---|
| `ci.yml` | On each push to `develop1` or `master`, and on pull requests to `master` | Tests the five microservices in parallel and saves their JaCoCo reports; runs ESLint, the tests and the build of the frontend; then starts the whole system with Docker Compose and checks it through nginx, including two players meeting in a room, a finished game reaching the history and an outside `POST` to the history being refused |
| `release.yml` | When a tag like `v2.1.0` is pushed | Runs the same checks, publishes the Docker images in GitHub Container Registry with the version as their tag, and creates the GitHub release with the jars |

If any check fails, nothing is published. The text of a release comes from `.github/releases/<tag>.md` if that file exists (its first line, `# v2.2.0 – …`, is the title); otherwise GitHub generates it. Each image is pushed up to 4 times, because GitHub Container Registry sometimes refuses the first push of a new version and accepts it a moment later, and one image that fails does not cancel the others.

## Development without Docker

Each part can be run on its own; the steps are in its README. It is more convenient for development, because frontend changes show up instantly (requires Node.js) and game-service starts from IntelliJ (in memory if there is no `DB_URL`).
