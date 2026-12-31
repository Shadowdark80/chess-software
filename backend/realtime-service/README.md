# realtime-service

Live updates for the chess rooms. Browsers subscribe over WebSocket to one game or one room, and every change that game-service or room-service reports is sent to them at once: the rival's move, the end of the game, the guest joining the room. Spectators use the same connection, so anybody can watch a game live.

It has one responsibility, keeping connections and broadcasting changes. It knows no chess rules, stores no games and has no database: the connections only live in memory.

## Hexagonal architecture

```
software.ulpgc.chess.realtime
├── Main                              composition: reads PORT and PING_SECONDS and starts
├── architecture                      standard Java only, knows no WebSocket, HTTP or JSON
│   ├── model                         Channel, ChannelKind (games, rooms), Notice
│   ├── domain                        BroadcastUseCase (the Observable)
│   ├── ports
│   │   ├── in                        BroadcastService
│   │   └── out                       Subscriber (the Observer)
│   └── dtos                          PublishResponse, HealthResponse, ErrorResponse
└── infrastructure/adapters
    ├── http                          RealtimeHttpServer, RealtimeController, ErrorHandler (Javalin + Gson)
    └── websocket                     WebSocketSubscriber, NoticeJson
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- **Observer across the network.** `BroadcastUseCase` is the Observable: for each channel it keeps the set of subscribers and `publish` sends the notice to all of them. `Subscriber` is the Observer interface (`receive(Notice)`, `isOpen()`), and `WebSocketSubscriber` is the concrete observer that wraps one browser connection. The use case only knows the interface (DIP), so its tests use plain fake subscribers.
- A subscriber that is closed or throws while sending is removed, and the rest still get the notice. A channel without subscribers is forgotten, so memory does not grow with every game ever played.
- The data of a notice is kept as raw JSON (`Notice.data` is a `String`): the game or the room reaches the browser exactly as game-service or room-service wrote it, without realtime-service having to know their format.

## Contract

### WebSocket (public, through nginx)

| Route | What you receive |
|---|---|
| `WS /ws/games/{id}` | Every change of that game |
| `WS /ws/rooms/{code}` | Every change of that room (the game starts, the room closes) |

Each message is a notice:

```json
{"channel": "games", "id": "3f2a…", "event": "GAME_UPDATED", "data": {"id": "3f2a…", "status": "IN_PROGRESS", "moves": [ … ], …}}
```

Subscribing needs no token, like the public `GET` routes of game-service and room-service: watching is allowed, playing is not (moves still need a token in game-service). An unknown channel (`/ws/players/…`) or an invalid id is closed with code `1008` (policy violation).

The server sends a WebSocket ping every `PING_SECONDS` (20 s). nginx closes a proxied connection after 75 s without data and Jetty after 3 × `PING_SECONDS`; the pings keep idle connections (a player thinking) alive, and a connection that stops answering is closed and forgotten.

### HTTP (internal)

| Method and route | Body | Answer |
|---|---|---|
| `POST /notices` | `{"channel": "games"|"rooms", "id": "…", "event": "GAME_UPDATED", "data": {…}}` | `202 {"delivered": 2}`: how many connected clients received it |
| `GET /health` | | `200 {"status": "UP", "connections": 3}` |

`POST /notices` is **internal**: only game-service and room-service call it, through the Docker network. It is not under `/ws` or `/api`, so nginx does not route it, and nginx also refuses anything but `GET` under `/ws` (403). The service publishes no port.

Errors return `{"status": <code>, "message": "<reason>"}`: 400 for a missing body or field, a field that is not text, an unknown channel, an invalid id or event name; 500 for anything unexpected.

## Design decisions

- **Notices are not retried and may be lost.** If realtime-service is down or restarts, the notices of that moment are lost. That is acceptable because they are only a shortcut: the browser asks game-service (or room-service) for the current state every time its connection opens, and while it is not connected it asks every second, as it did before this service existed.
- **Order.** game-service sends the notices asynchronously, so two quick moves could arrive in the wrong order. The browser keeps the copy of the game that has gone further (more moves, and finished counts as further than the same position in progress), so an older notice never replaces a newer state.
- **One replica.** The connections live in the memory of the process. With two replicas, a notice posted to one would not reach the browsers connected to the other; `ip_hash` would not solve it, because game-service would still post each notice to only one replica. Several replicas would need a shared channel between them (for example Redis publish/subscribe), which is not needed for this project (YAGNI). `docker-compose.yml` starts one.
- **Sending is synchronized per connection**, because a WebSocket sends one message at a time and two notices of the same game can arrive at once.

## Configuration (environment variables)

| Variable | Default | Use |
|---|---|---|
| `PORT` | `8085` | HTTP and WebSocket port |
| `PING_SECONDS` | `20` | Seconds between pings to each connection |

## Running

Requirements: JDK 26 and Maven 3.9.

```bash
mvn test                                    # tests + coverage report in target/site/jacoco
mvn package -DskipTests                     # builds target/realtime-service.jar
java -jar target/realtime-service.jar
```

To see it working without the rest of the system, connect with any WebSocket client to `ws://localhost:8085/ws/games/g1` and publish:

```bash
curl -X POST localhost:8085/notices -d '{"channel":"games","id":"g1","event":"GAME_UPDATED","data":{"moves":[]}}'
```

In the full deployment, the root `docker-compose.yml` starts it behind nginx, and game-service and room-service receive `REALTIME_SERVICE_URL=http://realtime-service:8085`.

## Verification

13 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- The model: valid and invalid channels and ids, events in capitals, required fields.
- The use case with fake subscribers: a notice reaches only its channel, a closed or failing subscriber is removed while the others still receive it, unsubscribing forgets empty channels, 200 clients subscribing and leaving at the same time.
- The JSON of a notice, read and written back without changing the data.
- The server end to end on a random port with real WebSocket clients (`java.net.http.WebSocket`): two clients of a game receive the notice and a client of another game does not, pings arrive, a closed connection is forgotten, an unknown channel is closed with 1008, and every error code.

Results:
- JaCoCo coverage: 96 % of lines and 91 % of branches. Only `Main` is left out.
- Highest cyclomatic complexity per method, measured with PMD: 3.
- Through nginx with Docker: a move reaches the other player and a spectator in a median of about 30 ms (about 80 ms until it is drawn in another browser); an idle connection stays open for more than 95 s; with realtime-service stopped, moves are still accepted and the browsers fall back to asking every second, and they reconnect by themselves about 1.5 s after it starts again.
