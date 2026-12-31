# frontend · Gambito

Web application of `chess-software`, built with React + Vite in JavaScript. With it you can:
- Create an account or log in, through `authentication-service`.
- Create a room or join one with a 5-letter code.
- Play the game on an interactive board.
- Resign.
- Browse the history of finished games and replay them move by move.

It has a dark theme (default) and a light one, and adapts to mobile screens.

## Light hexagonal architecture

The structure is the same as the backend's: `architecture` (what the system can do, without knowing the outside world) and `infrastructure` (what connects to the real world).

```
src
├── main.jsx                          composition root: picks the adapters and injects them
├── architecture/                     imports nothing from infrastructure or ui
│   ├── domain/                       pure functions: board, notation, game status
│   │   ├── board.js                  parseBoard, toApiBoard, initialBoard, applyMove, boardAfter, squaresFor, capturedPieces
│   │   ├── notation.js               glyphs, names, move pairs, result text
│   │   ├── status.js                 what the status banner says (your turn, you won…)
│   │   ├── progress.js               how far a game has gone, to ignore older copies of it
│   │   ├── username.js               username rule, the same as in player-service
│   │   ├── password.js               password rule, the same as in authentication-service
│   │   └── domain.test.js
│   ├── ports/                        contracts documented with JSDoc
│   │   ├── GameServicePort.js        game-service: create, get, move, resign
│   │   ├── RoomServicePort.js        rooms: create, join, close, find, listWaiting
│   │   ├── PlayerIdentityPort.js     player of the tab: current, register, login, isStillValid, forget
│   │   ├── HistoryPort.js            finished games: save, list, get
│   │   └── LiveUpdatesPort.js        realtime-service: watch a game or a room
│   └── application/                  interaction use cases; they only know the ports
│       ├── playerUseCases.js         create an account, log in, leave
│       ├── roomUseCases.js           create, join with a code, close, open rooms, watch a room
│       ├── gameUseCases.js           load, move, resign, watch; archives the game when it ends
│       ├── historyUseCases.js        list and replay games
│       └── application.test.js
├── infrastructure/
│   └── adapters/                     implementations of the ports
│       ├── http/                     GameHttpAdapter (/api/games), AuthenticationHttpAdapter (/api/auth),
│       │                             RoomHttpAdapter (/api/rooms), HistoryHttpAdapter (/api/history), httpClient
│       ├── websocket/                WebSocketLiveAdapter (/ws, reconnects by itself)
│       ├── mock/                     MockGameAdapter (in-memory double of game-service) and
│       │                             NoLiveUpdatesAdapter (no realtime-service): tests and demo mode
│       ├── local/                    LocalRoomAdapter, LocalHistoryAdapter, SessionPlayerAdapter, playerSession, storageMap
│       ├── serviceError.js           error with the status code (400, 404, 409, 422, 503)
│       └── adapters.test.js
└── ui/                               input adapter: React components and pages
    ├── App.jsx, servicesContext.js
    ├── hooks/                        useHashRoute, useLiveUpdates, usePolling, useTheme, useErrorHandler, toastContext
    ├── components/                   Board, PlayerCard, MoveList, StatusBanner, ConfirmButton, Header, ToastProvider
    ├── pages/                        Welcome, Home, Room, Game, History, Replay
    └── styles/global.css             design tokens (CSS variables) and styles
```

Dependencies go in one direction only:

| Folder | Can import |
|---|---|
| `architecture/domain` | nothing |
| `architecture/application` | `domain` and `ports` |
| `infrastructure/adapters` | `architecture` |
| `ui` | `architecture` (domain to draw; the use cases reach it through `servicesContext`) |
| `main.jsx` | everything: it is the only one that creates adapters |

- The UI never builds network requests: it calls the use cases, which talk to the ports.
- The communication adapter can be replaced by a double without touching anything else: with `VITE_USE_MOCK=true` the `MockGameAdapter` and the `SessionPlayerAdapter` are used, and the tests use the same doubles.

### Player identity

`AuthenticationHttpAdapter` creates the account (`POST /api/auth/register`) or logs in (`POST /api/auth/login`). `authentication-service` answers with a token and the player, whose id comes from `player-service`.

- The tab remembers the player and the token in `sessionStorage`, so **each tab can be a different player**. The password is never stored.
- The shared `httpClient` sends the token to `game-service` in the header `Authorization: Bearer`. The UI never sees it.
- After a reload the session is checked with `GET /api/auth/me`. If it has expired, there or in the middle of a game, the tab goes back to the login, and after logging in it returns to the same game.
- A token in `sessionStorage` can be read by any script running in the page, so the app loads no third-party scripts.

### Rooms

`RoomHttpAdapter` talks to `room-service` with the player's token: it opens a room (`POST /api/rooms`), lists the open ones, joins (`POST /api/rooms/{code}/join`) and closes (`POST /api/rooms/{code}/close`). room-service creates the game when the rival joins, so rooms work between different computers.

- The host waits on the room page, which is told by realtime-service when the guest joins (or asks for the room every second while that connection is not open) and enters the game as soon as it has a `gameId`. If the room is closed, it goes back home.
- A player only has one room waiting at a time: while it waits, *Crear sala nueva* becomes *Volver a tu sala* (back to your room).
- The errors of room-service (unknown or malformed code, own room, room taken, game-service down) are shown in Spanish.

In demo mode (`VITE_USE_MOCK=true`), `LocalRoomAdapter` does the same in `localStorage`, shared by the tabs of one browser.

### History (history-service)

`HistoryHttpAdapter` implements `HistoryPort` over history-service:

- The *Historial* page lists the finished games of the connected player (`GET /api/history/games?playerId=…`), the same in every browser, and the replay page loads one game with its moves (`GET /api/history/games/{id}`).
- `save` does nothing: game-service archives each game itself when it ends.
- That happens a moment after the last move, so when *Ver repetición* is opened right away and the game is not there yet, the adapter asks again for about three seconds before saying so. The history page has an *Actualizar* (refresh) button and says that a game that has just finished may take a few seconds to appear.
- The errors are shown in Spanish, also when history-service is stopped.

Games kept in `localStorage` by earlier versions (key `chess.history`) are **not migrated** to history-service: they stay in that browser and are no longer shown. In demo mode (`VITE_USE_MOCK=true`), `LocalHistoryAdapter` is still used and stores the games this browser saw finish.

### Live updates (realtime-service)

`WebSocketLiveAdapter` implements `LiveUpdatesPort`: it opens `/ws/games/{id}` or `/ws/rooms/{code}` (through nginx, or the Vite proxy in development) and passes on the game or room of each notice. The `useLiveUpdates` hook joins it with the old polling:

- When the connection opens, the page asks the service for the current state once (notices sent while it was not connected are lost), and then it stops asking: in the Docker test, 0 requests to `/api/games/{id}` in 5 s with the connection open.
- If the connection drops, the adapter reconnects by itself after 0.5, 1, 2, 4 and then every 8 s, and meanwhile the page asks every second, as before. With no WebSocket in the browser, it only asks every second.
- The game page shows *En directo* or *Sin conexión en directo: se actualiza cada segundo* under the status.
- Notices can arrive out of order, so `newestGame` (domain, `progress.js`) keeps the copy that has gone further: every move counts two and the end one more. Polling answers and the player's own moves go through the same check.
- Spectators (any logged-in player who opens `#/game/{id}` and does not play it) get the same updates.
- In demo mode, `NoLiveUpdatesAdapter` never connects, so the pages ask every second as they always did.

## Running

Requirements: Node.js 20 or later.

```bash
npm install
cp .env.example .env        # optional
```

**With the backend.** Start these services, and then the frontend:

| Service | Port | Environment variables to set |
|---|---|---|
| `backend/player-service` | 8081 | `PORT=8081` |
| `backend/authentication-service` | 8082 | `TOKEN_SECRET=<32+ characters>` |
| `backend/room-service` | 8083 | `TOKEN_SECRET=<the same value>` |
| `backend/game-service` | 8080 | `TOKEN_SECRET=<the same value>`, `HISTORY_SERVICE_URL=http://localhost:8084` |
| `backend/history-service` | 8084 | none (in memory without `DB_URL`) |
| `backend/realtime-service` | 8085 | none; also set `REALTIME_SERVICE_URL=http://localhost:8085` in game-service and room-service |

```bash
npm run dev                 # http://localhost:5173
```

Vite forwards `/api/auth` to `VITE_AUTH_TARGET`, `/api/rooms` to `VITE_ROOMS_TARGET`, `/api/history` to `VITE_HISTORY_TARGET`, the rest of `/api` to `VITE_API_TARGET` and the `/ws` WebSockets to `VITE_REALTIME_TARGET`, so there are no CORS problems. In production nginx does that forwarding.

**Without the backend (demo mode).** Games are simulated in the browser and chess rules are not checked:

```bash
VITE_USE_MOCK=true npm run dev            # bash
$env:VITE_USE_MOCK="true"; npm run dev    # PowerShell
```

### Simulating two players

1. Open `http://localhost:5173`, choose **Crear cuenta** (create account), type a username and a password, and click **Crear sala nueva** (create a new room). You will see the code.
2. Open **another tab** with the same address (each tab keeps its own session), create another account and join with the code, or click *Unirse* (join) in the list of open rooms.
3. The first tab plays white and the second plays black, with the board flipped. To move, click one of your pieces and then the destination square.

## Environment variables

| Variable | Default | Use |
|---|---|---|
| `VITE_API_TARGET` | `http://localhost:8080` | Target of the `/api` proxy in development (game-service) |
| `VITE_AUTH_TARGET` | `http://localhost:8082` | Target of the `/api/auth` proxy in development (authentication-service) |
| `VITE_ROOMS_TARGET` | `http://localhost:8083` | Target of the `/api/rooms` proxy in development (room-service) |
| `VITE_HISTORY_TARGET` | `http://localhost:8084` | Target of the `/api/history` proxy in development (history-service) |
| `VITE_REALTIME_TARGET` | `ws://localhost:8085` | Target of the `/ws` WebSocket proxy in development (realtime-service) |
| `VITE_USE_MOCK` | `false` | `true` uses the in-browser doubles instead of the microservices |

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Development server |
| `npm test` | Vitest tests: domain, adapters and use cases with doubles |
| `npm run lint` | ESLint |
| `npm run build` | Builds into `dist/` |

## Docker

```bash
docker build -t chess-frontend .
docker run -p 3000:80 chess-frontend
```

The image builds with Node and serves `dist/` with nginx, falling back to `index.html`.

## Design

- **Palette:** dark ink with a champagne accent, and an ivory and sage green board. Everything is defined as CSS variables in `global.css`, with an alternative light theme that respects `prefers-color-scheme`.
- **Typography:** Inter, with system fonts as fallback.
- **Pieces:** Unicode glyphs in their text variant, with outline and shadow.
- **Board:** it flips when you play black. It highlights the selected square and the last move, and shows the coordinates on the edges.
- **Accessibility:** each square is a button with its name and piece, focus is visible and `prefers-reduced-motion` is respected.
- **No browser dialogs:** the confirmation to resign appears inside the page.
