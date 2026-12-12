# chess-software

A system of rooms to play chess between two people: project for Software Engineering II (ULPGC). It is a microservice-oriented application, with separate frontend and backend and hexagonal architecture in both.

| Part | Folder | Documentation |
|---|---|---|
| Frontend (React + Vite) | `frontend/` | [frontend/README.md](frontend/README.md) |
| game-service: game logic (Java 26 + Javalin + PostgreSQL) | `backend/game-service/` | [backend/game-service/README.md](backend/game-service/README.md) |
| Gateway and load balancing | `nginx/nginx.conf` | this README |

```
browser ──► nginx :80 ──┬─► frontend (nginx serving the static files)
                        └─► /api/games ─► game-service (N replicas) ─► game-db (PostgreSQL)
```

## Running with Docker

This is the recommended way: you do not need to install Java, Maven, Node.js or PostgreSQL, because each container brings its own.

### Requirements

[Docker Desktop](https://www.docker.com/products/docker-desktop) with WSL 2 on Windows, or Docker Engine with the Compose plugin.

### Start

```bash
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
# edit .env and set your own password in POSTGRES_PASSWORD
docker compose up --build -d
```

Open **http://localhost**. To play against yourself, open a second tab: each tab is a different player.

| Service | What it is | Port on your computer |
|---|---|---|
| `nginx` | Single entry point: `/` goes to the frontend and `/api/games` to game-service | `NGINX_PORT` (80) |
| `frontend` | The built React application | none (internal network only) |
| `game-service` | Games microservice | none |
| `game-db` | game-service's own PostgreSQL, with the `game-db-data` volume | none |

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
| `HISTORY_SERVICE_URL` | empty | Will be filled in when history-service exists |

The `.env` file is in `.gitignore`: credentials are never pushed to the repository.

## Development without Docker

Each part can be run on its own; the steps are in its README. It is more convenient for development, because frontend changes show up instantly (requires Node.js) and game-service starts from IntelliJ (in memory if there is no `DB_URL`).
