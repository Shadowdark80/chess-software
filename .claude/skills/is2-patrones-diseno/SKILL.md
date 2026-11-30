---
name: is2-patrones-diseno
description: Aplica o revisa en el proyecto de ajedrez Java los patrones de diseño de IS2 (Factory Method, Singleton, Iterator, Command, Observer, Adapter, Decorator) tal como los define el temario.
---

# Patrones de diseño (IS2)

Úsala cuando un problema de diseño del proyecto `chess-software` encaje en uno de los patrones del temario de Ingeniería del Software II, o al revisar si un patrón está bien aplicado. Un patrón es la solución práctica que cumple un principio (ver skill `is2-diseno-oo`): al proponerlo, di siempre qué principio cumple.

No apliques un patrón solo por aplicarlo (YAGNI). Úsalo cuando el problema que resuelve esté presente.

## Creacionales

### Factory Method (versión del temario)

En el temario, Factory Method es un **método de clase (`static`) público** que encapsula la creación del objeto, con los **constructores privados** para impedir `new` desde fuera. Úsalo cuando crear el objeto implique lógica (valores iniciales, validación, nombres que expliquen la intención).

```java
// MAL: el llamador tiene que saber cómo se monta una partida nueva
Game g = new Game(id, creator, null, GameState.WAITING_FOR_PLAYER,
                  List.of(), BoardFactory.createStandardBoard(), PieceColor.WHITE, null);

// BIEN: método de fábrica con nombre expresivo
Game g = Game.createNew(id, creator);
```

Nota: un `record` siempre tiene constructor canónico público. Si necesitas que la fábrica sea la única vía de creación, usa una clase con constructor `private` en vez de un `record`.

### Singleton

Garantiza una única instancia con acceso global: constructor `private`, campo `private static` con la instancia y método `public static` de acceso.

```java
public final class ServerConfig {
    private static final ServerConfig INSTANCE = new ServerConfig();
    private ServerConfig() { /* carga de configuración */ }
    public static ServerConfig getInstance() { return INSTANCE; }
}
```

Úsalo con mucha moderación: un Singleton es estado global y acopla a quien lo llama (choca con DIP e inyección de dependencias). **No** hagas Singleton de repositorios ni de casos de uso: créalos una vez en `Main` e inyéctalos. Solo tiene sentido para recursos realmente únicos y sin estado de negocio.

## Comportamiento

### Iterator

Recorre los elementos de una colección sin exponer cómo están almacenados. En Java: `Iterable<T>` (crea iteradores con `iterator()` y habilita el for-each) e `Iterator<T>` (`hasNext()`, `next()`).

```java
// MAL: exponer la estructura interna para poder recorrerla
public Map<Coordinates, Piece> getPieces() { return pieces; }

// BIEN: el tablero se puede recorrer sin conocer su representación
public record Board(Map<Coordinates, Piece> pieces) implements Iterable<Map.Entry<Coordinates, Piece>> {
    @Override
    public Iterator<Map.Entry<Coordinates, Piece>> iterator() {
        return pieces.entrySet().iterator(); // pieces ya es inmutable (Map.copyOf)
    }
}

for (var square : board) { ... }
```

### Command

Encapsula una solicitud como un objeto: permite parametrizar, encolar, registrar y deshacer/rehacer. Cumple **OCP**: se añaden comandos nuevos sin tocar el invocador. En MVC, las acciones del usuario de la vista se traducen a comandos.

Encaja en el proyecto para las acciones que llegan por la red (crear sala, unirse, mover, abandonar) o para deshacer movimientos en el frontend.

```java
// MAL: el invocador crece con cada acción nueva
void handle(String action, Map<String, String> data) {
    if (action.equals("create")) { ... }
    else if (action.equals("join")) { ... }
    else if (action.equals("move")) { ... }
}

// BIEN: cada comando encapsula su lógica; el invocador no cambia
interface Command { void execute(); }

class MakeMoveCommand implements Command {
    private final RegisterMoveUseCase useCase;
    private final String gameId;
    private final Move move;
    MakeMoveCommand(RegisterMoveUseCase useCase, String gameId, Move move) { ... }
    public void execute() { useCase.execute(gameId, move); }
}

Map<String, Function<Map<String, String>, Command>> commands = Map.of(
    "create", data -> new CreateGameCommand(createGame, data),
    "move",   data -> new MakeMoveCommand(registerMove, data.get("gameId"), parseMove(data)));
commands.get(action).apply(data).execute();
```

Si necesitas deshacer, añade `undo()` a la interfaz y guarda el estado previo en el comando (los `Game` inmutables lo facilitan: basta con recordar la instancia anterior).

### Observer

Relación de suscripción uno-a-muchos: cuando el observable cambia, notifica a todos sus observadores. El observable mantiene la lista y solo conoce la **interfaz** `Observer` (aplica **DIP**), lo que evita referencias circulares entre ambos.

Encaja para avisar a los dos jugadores y a los espectadores cuando se registra un movimiento, sin que el caso de uso conozca WebSocket.

```java
// MAL: el caso de uso depende del adaptador concreto de WebSocket
class RegisterMoveUseCase {
    private final WebSocketServer ws;
    ... ws.broadcast(roomId, json); ...
}

// BIEN: el caso de uso notifica a una abstracción
interface GameObserver { void onMoveRegistered(Game game, Move move); }

class RegisterMoveUseCase {
    private final List<GameObserver> observers = new ArrayList<>();
    void subscribe(GameObserver o) { observers.add(o); }
    Game execute(String gameId, Move move) {
        Game updated = ...;
        observers.forEach(o -> o.onMoveRegistered(updated, move));
        return updated;
    }
}

class WebSocketGameNotifier implements GameObserver { ... } // adaptador de salida
```

Desregistra los observadores que ya no se usan (por ejemplo al cerrar una sala) para no crear fugas de memoria.

## Estructurales

### Adapter

Envuelve una clase de una librería o framework con una interfaz que cumple las expectativas de nuestro código y traduce las llamadas. Protege del acoplamiento fuerte al framework y permite sustituirlo. El temario pone el ejemplo de no usar `Request`/`Response` de Spark directamente sino interfaces propias `Input`/`Output`.

En arquitectura hexagonal, **todo adaptador de entrada o salida es un Adapter**: el adaptador HTTP traduce peticiones del framework a llamadas al caso de uso; el adaptador de persistencia traduce `GameRepositoryPort` a la API de la base de datos.

```java
// MAL: el código de aplicación trabaja con tipos del framework
void createRoom(spark.Request req, spark.Response res) { ... }

// BIEN: interfaces propias y un adaptador que traduce
interface Input  { String param(String name); String body(); }
interface Output { void status(int code); void json(String body); }

class SparkInput implements Input {
    private final spark.Request request;
    SparkInput(spark.Request request) { this.request = request; }
    public String param(String name) { return request.params(name); }
    public String body() { return request.body(); }
}
```

### Decorator

Añade comportamiento dinámicamente envolviendo el objeto original en otro que implementa la misma interfaz. Alternativa a la herencia para extender, y cumple **SRP**: cada decorador aporta una sola funcionalidad (logs, persistencia, eventos...) sin modificar la clase base.

```java
// MAL: meter logs y métricas dentro del repositorio
class InMemoryGameRepository implements GameRepositoryPort {
    public void save(Game g) { System.out.println("saving " + g.id()); games.put(g.id(), g); }
}

// BIEN: un decorador por responsabilidad, combinables
class LoggingGameRepository implements GameRepositoryPort {
    private final GameRepositoryPort inner;
    LoggingGameRepository(GameRepositoryPort inner) { this.inner = inner; }
    public void save(Game game) {
        System.out.println("Saving game " + game.id());
        inner.save(game);
    }
    public Optional<Game> findById(String id) { return inner.findById(id); }
}

GameRepositoryPort repo = new LoggingGameRepository(new InMemoryGameRepository());
```

El decorador debe respetar el contrato del objeto decorado (LSP): no cambia el significado de `save` ni de `findById`, solo añade.

## Checklist al proponer un patrón

1. ¿Qué problema concreto del código resuelve? Si no hay problema, no lo uses.
2. ¿Qué principio cumple (OCP, DIP, SRP...)? Dilo explícitamente.
3. ¿Mantiene el dominio y los casos de uso libres de framework?
4. ¿Las piezas nuevas se pueden sustituir por dobles de prueba?
5. ¿Está aplicado como lo define el temario (por ejemplo, Factory Method con método `static` y constructor privado)?
