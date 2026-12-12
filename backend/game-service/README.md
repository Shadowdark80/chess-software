# game-service

Microservicio con la **lógica del juego** de `chess-software`: crea partidas entre dos jugadores, valida y registra movimientos, controla turnos, detecta jaque mate y tablas por ahogado, permite rendirse y avisa a `history-service` cuando una partida termina.

No gestiona salas ni usuarios. `room-service` lo llama cuando el rival se une a una sala, y los usuarios viven en `user-service`. De los jugadores, este servicio solo guarda el id y el nombre que le llegan.

## Arquitectura hexagonal

```
software.ulpgc.chess.game
├── Main                              composición: elige adaptadores según el entorno y arranca
├── architecture                      solo Java estándar, no conoce infrastructure
│   ├── model                         Game, Board, BoardFactory, Move, Piece, Player, Coordinates,
│   │                                 File, Rank, PieceColor, PieceType, GameStatus, GameResult
│   ├── domain                        GameUseCase (caso de uso), MoveValidator, GameReferee,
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

- Las dependencias van de `infrastructure` a `architecture`, nunca al revés.
- `GameUseCase` solo conoce los puertos, así que cualquier adaptador se sustituye por un doble de prueba. Los tests usan `InMemoryGameRepository` y un publicador que es una lambda.
- **Strategy y OCP:** cada tipo de pieza tiene su `MovementRule` en un `Map<PieceType, MovementRule>`. Añadir una regla no obliga a tocar un `switch`.
- **Inmutabilidad:** `Game` y `Board` son records. Cada movimiento devuelve una partida nueva.

## Contrato HTTP

Todas las rutas aceptan y devuelven JSON. nginx redirige `/api/games` a este servicio sin reescribir la ruta.

| Método | Ruta | Cuerpo | Respuesta |
|---|---|---|---|
| POST | `/api/games` | `{"whitePlayer":{"id":"u1","name":"Ana"},"blackPlayer":{"id":"u2","name":"Bob"}}` | 201 + partida |
| GET | `/api/games/{id}` | | 200 + partida |
| GET | `/api/games/{id}/moves` | | 200 + lista de movimientos |
| POST | `/api/games/{id}/moves` | `{"playerId":"u1","from":"e2","to":"e4"}` | 200 + partida |
| POST | `/api/games/{id}/resign` | `{"playerId":"u1"}` | 200 + partida terminada |
| GET | `/health` | | 200 `{"status":"UP"}` |

Ejemplo de partida (`board` incluye todas las casillas ocupadas; aquí se recorta):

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

- `status` vale `IN_PROGRESS` o `FINISHED`.
- `result` solo aparece cuando la partida ha terminado.
- `outcome` vale `WHITE_WINS`, `BLACK_WINS` o `DRAW`.
- `reason` vale `CHECKMATE`, `STALEMATE` o `RESIGNATION`.

### Errores

Todos los errores devuelven `{"status": <código>, "message": "<motivo>"}`. Se traducen en un único sitio, `ErrorHandler`, mediante un mapa de tipo de excepción a código. Se usan las excepciones estándar de Java, sin clases propias:

| Código | Cuándo | Excepción |
|---|---|---|
| 400 | Falta un campo, el cuerpo está vacío o el JSON está mal formado | `NullPointerException`, `JsonParseException` |
| 404 | La partida no existe | `NoSuchElementException` |
| 409 | No es tu turno, la partida ya terminó o el jugador no está en la partida | `IllegalStateException` |
| 422 | Movimiento inválido, casilla inexistente o datos que incumplen las reglas (p. ej. un jugador contra sí mismo) | `IllegalArgumentException` |
| 500 | Error inesperado, por ejemplo de base de datos | cualquier otra |

## Reglas implementadas y límites

Las reglas se validan en este orden. Cada movimiento rechazado indica el motivo.
1. En la casilla de origen hay una pieza del jugador que mueve, y es su turno.
2. El destino no está ocupado por una pieza propia.
3. El movimiento corresponde a la pieza:
   - El peón avanza una casilla, o dos desde su fila inicial si el camino está libre, y captura en diagonal hacia delante.
   - El caballo salta en L, y por tanto ignora las piezas intermedias.
   - El alfil, la torre y la dama se mueven en sus direcciones y no pueden saltar piezas.
   - El rey se mueve una casilla.
4. El movimiento no deja al propio rey en jaque, lo que incluye las piezas clavadas.

Tras cada movimiento:
- Un peón que llega a la última fila se **promociona automáticamente a dama**.
- Si el rival no tiene ningún movimiento legal, la partida termina: si está en jaque es **jaque mate** (gana quien movió) y si no, **ahogado** (tablas).
- Rendirse (`/resign`) da la victoria al rival.

**No implementado** (límites conocidos): enroque, captura al paso, elección de la pieza de promoción, tablas por triple repetición, regla de los 50 movimientos, tablas por acuerdo y reloj.

**Tiempo real:** el servicio no envía avisos. Hasta que exista `realtime-service`, el frontend consulta el estado con `GET /api/games/{id}` (polling).

## Persistencia

Si existe `DB_URL`, se usa PostgreSQL con `JdbcGameRepository`. El esquema está en `src/main/resources/db/V1__create_games.sql` y se aplica al arrancar con `CREATE TABLE IF NOT EXISTS`.

| Tabla | Columnas |
|---|---|
| `games` | `id`, `white_id`, `white_name`, `black_id`, `black_name`, `status`, `outcome`, `end_reason`, `created_at`, `updated_at` |
| `moves` | `game_id` (FK a `games`, borrado en cascada), `ply` (número de movimiento), `from_square`, `to_square` |

El tablero no se guarda. Se reconstruye **reproduciendo los movimientos** sobre el tablero inicial, así que solo hay una fuente de verdad. Como el estado vive en la base de datos y no en memoria, se pueden levantar varias réplicas del servicio detrás de nginx.

Si `DB_URL` no está definida, el servicio usa `InMemoryGameRepository`. Sirve para desarrollo, pero las partidas se pierden al reiniciar.

## Configuración (variables de entorno)

| Variable | Por defecto | Uso |
|---|---|---|
| `PORT` | `8080` | Puerto HTTP |
| `DB_URL` | (vacía: memoria) | p. ej. `jdbc:postgresql://game-db:5432/games` |
| `DB_USER` / `DB_PASSWORD` | vacías | Credenciales de la base de datos. Nunca van en el código |
| `HISTORY_SERVICE_URL` | (vacía: solo log) | p. ej. `http://history-service:8080`. Al terminar una partida se hace `POST {url}/api/history/games` con el JSON de la partida |

Si `history-service` no responde, el error se registra en el log y la partida sigue adelante. El envío es asíncrono.

## Ejecución

Requisitos: JDK 26 y Maven 3.9.

```bash
mvn test                                   # tests + informe de cobertura en target/site/jacoco
mvn package -DskipTests                    # genera target/game-service.jar
java -jar target/game-service.jar          # en memoria, puerto 8080
```

Con Docker (multi-stage: Maven + JDK 26 para compilar, JRE 26 Alpine para ejecutar):

```bash
docker build -t game-service .
docker run -p 8080:8080 -e DB_URL=jdbc:postgresql://host:5432/games -e DB_USER=... -e DB_PASSWORD=... game-service
```

En el despliegue completo lo levantará el `docker-compose.yml` de la raíz, junto con su base de datos `game-db`, detrás de nginx.

## Verificación

Hay 84 tests JUnit 5 en `src/test/java`, con la misma estructura de paquetes que el código:
- Modelo y reglas de cada pieza, con casos legales e ilegales, bloqueo, capturas, promoción, jaque, pieza clavada, mate del pastor (fool's mate) y ahogado.
- El caso de uso con dobles en memoria. Se comprueba que el publicador se llama una sola vez al terminar.
- El mapeo de DTOs.
- La API HTTP de extremo a extremo en un puerto aleatorio, con todas las rutas y todos los códigos de error.
- El adaptador JDBC contra H2 en modo PostgreSQL (solo en tests). Incluye la persistencia tras un reinicio.
- El publicador HTTP contra un servidor falso.

Resultados:
- Cobertura con JaCoCo: 96 % de líneas y 98 % de ramas. Solo `Main` queda fuera.
- Complejidad ciclomática máxima por método, medida con PMD: 3.
