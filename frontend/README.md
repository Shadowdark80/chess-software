# frontend · Gambito

Web application of `chess-software`, built with React + Vite in JavaScript. With it you can:
- Choose a username, registered in `player-service`.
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
│   │   ├── username.js               username rule, the same as in player-service
│   │   └── domain.test.js
│   ├── ports/                        contracts documented with JSDoc
│   │   ├── GameServicePort.js        game-service: create, get, move, resign
│   │   ├── RoomServicePort.js        rooms: create, join, find, listWaiting
│   │   ├── PlayerIdentityPort.js     player of the tab: current, enter, forget
│   │   └── HistoryPort.js            finished games: save, list, get
│   └── application/                  interaction use cases; they only know the ports
│       ├── playerUseCases.js         enter with a name, leave
│       ├── roomUseCases.js           create a room, join with a code, open rooms
│       ├── gameUseCases.js           load, move and resign; archives the game when it ends
│       ├── historyUseCases.js        list and replay games
│       └── application.test.js
├── infrastructure/
│   └── adapters/                     implementations of the ports
│       ├── http/                     GameHttpAdapter (/api/games), PlayerHttpAdapter (/api/players), httpClient
│       ├── mock/MockGameAdapter.js   in-memory double of game-service (tests and demo mode)
│       ├── local/                    LocalRoomAdapter, LocalHistoryAdapter, SessionPlayerAdapter, playerSession, storageMap
│       ├── serviceError.js           error with the status code (400, 404, 409, 422, 503)
│       └── adapters.test.js
└── ui/                               input adapter: React components and pages
    ├── App.jsx, servicesContext.js
    ├── hooks/                        useHashRoute, usePolling, useTheme, toastContext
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

`PlayerHttpAdapter` registers the username in `player-service` (`POST /api/players`). If it is already taken (409), it recovers that player (`GET /api/players?username=`), so the same username always has the same id. The games use that id.

The tab remembers its player in `sessionStorage`, so **each tab can be a different player**. There are no passwords until `authentication-service` exists: anyone who types a registered username enters as that player.

### Services that do not exist yet

`room-service` and `history-service` are still pending. Meanwhile, their ports have local adapters:

| Port | Current adapter | Behaviour |
|---|---|---|
| `RoomServicePort` | `LocalRoomAdapter` | Rooms are stored in `localStorage`, which all browser tabs share. When the rival joins, it creates the game in game-service (host plays white), just as room-service will |
| `HistoryPort` | `LocalHistoryAdapter` | Stores the finished games this browser has seen |

To connect each service, it is enough to write its HTTP adapter in `src/infrastructure/adapters/http/` and swap it in `main.jsx`.

The game is refreshed by calling `GET /api/games/{id}` every second (polling), until `realtime-service` exists with WebSocket.

## Running

Requirements: Node.js 20 or later.

```bash
npm install
cp .env.example .env        # optional
```

**With the backend.** Start `backend/game-service` (port 8080 by default) and `backend/player-service` with the environment variable `PORT=8081`, and then:

```bash
npm run dev                 # http://localhost:5173
```

Vite forwards `/api/players` to `VITE_PLAYERS_TARGET` and the rest of `/api` to `VITE_API_TARGET`, so there are no CORS problems. In production nginx does that forwarding.

**Without the backend (demo mode).** Games are simulated in the browser and chess rules are not checked:

```bash
VITE_USE_MOCK=true npm run dev            # bash
$env:VITE_USE_MOCK="true"; npm run dev    # PowerShell
```

### Simulating two players

1. Open `http://localhost:5173`, type a username and click **Crear sala nueva** (create a new room). You will see the code.
2. Open **another tab** with the same address, type another username and join with the code, or click *Unirse* (join) in the list of open rooms.
3. The first tab plays white and the second plays black, with the board flipped. To move, click one of your pieces and then the destination square.

## Environment variables

| Variable | Default | Use |
|---|---|---|
| `VITE_API_TARGET` | `http://localhost:8080` | Target of the `/api` proxy in development (game-service) |
| `VITE_PLAYERS_TARGET` | `http://localhost:8081` | Target of the `/api/players` proxy in development (player-service) |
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
