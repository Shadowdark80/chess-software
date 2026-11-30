---
name: is2-diseno-oo
description: Revisa o escribe código Java del proyecto de ajedrez aplicando los fundamentos y principios de diseño de IS2 (cohesión, acoplamiento, SoC, SOLID, Demeter, DRY, YAGNI, diseño por contrato, static, clases internas).
---

# Diseño orientado a objetos (IS2)

Úsala al crear, revisar o refactorizar clases Java del proyecto `chess-software` (backend `software.ulpgc.chess`). Las reglas salen de los apuntes de Teoría de Ingeniería del Software II (ULPGC) y de los criterios de diseño del enunciado del proyecto.

La jerarquía del temario, que debes respetar al justificar una decisión:
- **Fundamento**: cualidad deseable (alta cohesión, bajo acoplamiento, modularidad, código expresivo, abstracción). "Tener la casa limpia".
- **Principio**: norma que ayuda a cumplir un fundamento (SRP, OCP, LSP, ISP, DIP, composición sobre herencia, Demeter, DRY, CoC, YAGNI). "No entrar con zapatos".
- **Patrón**: solución concreta que cumple el principio (ver skill `is2-patrones-diseno`). "Armario en la entrada".

Al revisar código, nombra siempre el fundamento o principio que se incumple y propone el cambio mínimo.

## 1. Código expresivo y simple

- Nombres descriptivos que hagan innecesarios los comentarios que explican *qué* hace el código.
- Funciones y clases pequeñas, con una sola tarea.
- No complicar más de lo necesario: si hay una alternativa más simple y efectiva, se usa esa.
- Estilo consistente (nomenclatura, indentación, espaciado) en todo el repositorio.

```java
// MAL
boolean chk(Game g, String u) { /* ... */ }

// BIEN
boolean isTurnOf(Game game, String userId) { /* ... */ }
```

## 2. Cohesión y SRP

Una clase debe tener **una y solo una razón para cambiar**. Un módulo cohesivo tiene todas sus funciones y datos relacionados con una única tarea.

Señal de alarma: una clase "Manager" que valida, persiste, notifica y formatea (el ejemplo del temario es `OrderManager`, que se divide en `OrderProcessor`, `InventoryManager` y `CustomerNotifier`).

```java
// MAL: un caso de uso que valida reglas, guarda y avisa a los jugadores
class MoveService {
    void move(String gameId, Move move) {
        // valida reglas de ajedrez
        // guarda en la base de datos con JDBC
        // envía el mensaje por WebSocket
    }
}

// BIEN: cada pieza con una sola razón para cambiar
class MoveValidator { boolean isLegal(Board board, Move move) { ... } }       // reglas
interface GameRepositoryPort { void save(Game game); }                         // persistencia
interface GameEventPublisher { void moveRegistered(Game game, Move move); }    // notificación
class RegisterMoveUseCase { /* orquesta las tres anteriores */ }
```

## 3. Separación de responsabilidades (arquitectura hexagonal)

El enunciado del proyecto exige separar interfaz, comunicación, dominio, persistencia y configuración. Reglas concretas:

- El **dominio** (`application/domain`) no importa nada de HTTP, WebSocket, JDBC, JSON ni del framework.
- Los **casos de uso** (`application/usecases`) dependen solo del dominio y de **puertos** (interfaces en `application/ports`), nunca de adaptadores concretos.
- La persistencia vive en un **adaptador de salida** que implementa un puerto definido por la aplicación (`InMemoryGameRepository implements GameRepositoryPort`).
- El modelo de partida está separado de la capa de transporte: los DTO/JSON de la API no son los records de dominio.
- Todo adaptador debe poder sustituirse por un doble de prueba sin tocar el caso de uso.

```java
// MAL: el caso de uso conoce el framework y el DTO de transporte
public class JoinGameUseCase {
    public void execute(io.javalin.http.Context ctx) {
        JoinRequest req = ctx.bodyAsClass(JoinRequest.class);
        ...
    }
}

// BIEN: el adaptador HTTP traduce y llama al caso de uso con tipos del dominio
public class JoinGameUseCase {
    private final GameRepositoryPort games;
    public JoinGameUseCase(GameRepositoryPort games) { this.games = games; }
    public Game execute(String roomId, User rival) { ... }
}
```

## 4. Acoplamiento, modularidad e inyección de dependencias

Bajo acoplamiento = un cambio en una clase no se propaga a otras; un módulo se puede reemplazar sin afectar a quien depende de él.

**Inyección de dependencias**: separa la creación de objetos de su uso. La clase no hace `new` de sus dependencias; se las pasan (preferentemente por constructor, campos `final`). El único sitio que conecta implementaciones concretas es el punto de arranque (`Main`).

```java
// MAL: el caso de uso crea su propia dependencia concreta
public class CreateGameUseCase {
    private final GameRepositoryPort repo = new InMemoryGameRepository();
}

// BIEN (como ya hace el proyecto)
public class CreateGameUseCase {
    private final GameRepositoryPort gameRepository;
    public CreateGameUseCase(GameRepositoryPort gameRepository) {
        this.gameRepository = gameRepository;
    }
}

// Main: el único lugar donde se eligen implementaciones
GameRepositoryPort repo = new InMemoryGameRepository();
CreateGameUseCase createGame = new CreateGameUseCase(repo);
```

Para una implementación inyectada de un solo uso (por ejemplo un doble de prueba) el temario permite una **clase anónima**, o mejor una lambda si el puerto es funcional.

## 5. Ley de Demeter ("no hables con extraños")

Un objeto solo habla con sus colaboradores cercanos: sus campos, sus parámetros y lo que crea. Evita cadenas de navegación por la estructura interna de otros.

```java
// MAL: el caso de uso navega por dentro de Game y Board
Piece p = game.currentBoard().pieces().get(move.fromSquare());

// BIEN: pide lo que necesita al objeto que lo sabe
Optional<Piece> p = game.pieceAt(move.fromSquare());
```

## 6. Principios SOLID y otros del temario

**OCP, abierto/cerrado.** Extender sin modificar. Añadir un tipo de pieza o una regla nueva no debe obligar a editar un `switch` gigante en varias clases.

```java
// MAL: cada pieza nueva obliga a tocar este método
boolean canMove(Piece piece, Move m) {
    switch (piece.type()) { case ROOK: ...; case BISHOP: ...; /* ... */ }
}

// BIEN: cada regla de movimiento es una extensión
interface MovementRule { boolean allows(Board board, Move move); }
Map<PieceType, MovementRule> rules = Map.of(
    PieceType.ROOK, new RookMovement(),
    PieceType.BISHOP, new BishopMovement());
```

**LSP, sustitución de Liskov.** Un subtipo debe poder usarse donde se espera el supertipo sin alterar la corrección del programa. Es un contrato de comportamiento, no solo de firmas. Prohibido en un subtipo: lanzar `UnsupportedOperationException` en un método heredado, endurecer precondiciones, debilitar postcondiciones o cambiar el significado del método.

```java
// MAL: un repositorio "de solo lectura" que rompe el contrato del puerto
class ReplayRepository implements GameRepositoryPort {
    public void save(Game g) { throw new UnsupportedOperationException(); }
}

// BIEN: separar el contrato (ver ISP) para que nadie herede lo que no cumple
interface GameReader { Optional<Game> findById(String id); }
interface GameWriter { void save(Game game); }
```

**ISP, segregación de interfaces.** No obligar a una clase a implementar métodos que no usa. Varias interfaces pequeñas mejor que una grande.

**DIP, inversión de dependencias.** Los módulos de alto nivel (casos de uso) no dependen de los de bajo nivel (JDBC, HTTP), ambos dependen de abstracciones (puertos). La interfaz la define quien la usa (la aplicación), no quien la implementa.

**Composición sobre herencia.** En lugar de heredar para reutilizar código, tener un objeto con esa funcionalidad como atributo. Usa herencia solo cuando hay una relación "es un" real que cumple LSP.

```java
// MAL: heredar de HashMap para reutilizar el almacenamiento
class InMemoryGameRepository extends HashMap<String, Game> implements GameRepositoryPort { ... }

// BIEN
class InMemoryGameRepository implements GameRepositoryPort {
    private final Map<String, Game> games = new ConcurrentHashMap<>();
}
```

**DRY.** Cada pieza de conocimiento tiene una única representación. Por ejemplo, la lógica de "cuál es el turno siguiente" vive en `PieceColor.getOpposite()` y no se repite en el caso de uso ni en el adaptador.

**CoC, convención sobre configuración.** Funcionar con configuración mínima y convenciones razonables (puertos por defecto, rutas relativas, nada de rutas absolutas de tu máquina).

**YAGNI.** No añadir funcionalidad, abstracciones ni patrones "por si acaso". Una interfaz con una sola implementación previsible y sin necesidad de sustituirla en tests es sospechosa. Excepción: los puertos de la arquitectura hexagonal, que el enunciado exige.

## 7. Abstracción y diseño por contrato

La interfaz de un objeto es un contrato: dice **qué** hace, no **cómo**. El diseño por contrato se apoya en dos principios:

- **Mínima sorpresa**: el componente se comporta de forma predecible, sin efectos secundarios ocultos. Un método `getX()` no modifica estado; un método de consulta no guarda en base de datos.
- **Mínimo compromiso**: la interfaz pública expone solo lo necesario. Atributos `private`, métodos auxiliares `private`, nada de devolver colecciones internas mutables.

```java
// MAL: expone el mapa interno mutable y sorprende al llamador
public Map<Coordinates, Piece> getPieces() { return pieces; }

// BIEN: copia defensiva / vista inmutable (como hace Board con Map.copyOf)
public Optional<Piece> getPieceAt(Coordinates c) { return Optional.ofNullable(pieces.get(c)); }
```

Valida las precondiciones en el borde (constructor compacto del `record`, inicio del método) y lanza excepciones con mensajes claros, como ya hacen `Piece`, `Board` y `Game`.

## 8. Clase vs objeto, `static` y clases internas

- Distingue lo que pertenece a la **clase** (`static`: compartido por todas las instancias, existe una vez al cargar la clase) de lo que pertenece a cada **objeto** (su estado).
- `static` solo para lo que no depende del estado de una instancia: constantes, métodos de fábrica, utilidades sin estado. Nunca para guardar estado mutable compartido (por ejemplo un `static Map<String, Game>` de partidas: eso es un repositorio inyectado).
- Una clase utilitaria tiene constructor `private` (como `BoardFactory`).
- **Clases internas**: úsalas para agrupar clases que pertenecen lógicamente a la externa.
  - Interna `static`: cuando no necesita acceder a la instancia externa (por ejemplo un `Builder` o un DTO auxiliar). Es la opción por defecto.
  - Interna no `static` (de objeto): solo cuando necesita interactuar con el estado de la instancia externa (por ejemplo un `Iterator` sobre las casillas del tablero). Recuerda que retiene una referencia a la externa.
  - Las clases anónimas son siempre internas de objeto.
- `abstract` significa "clase general" que no se instancia directamente (todas las clases son abstracciones). Úsala para una base común con comportamiento compartido; si solo hay contrato, usa `interface`.

## 9. Memoria: primitivos y envoltorios

- Usa primitivos (`int`, `boolean`) para valores que nunca pueden faltar: son más rápidos y no pueden ser `null`.
- Usa envoltorios (`Integer`) solo cuando se necesita un objeto (colecciones genéricas) o la ausencia de valor tiene sentido. Cuidado con el *unboxing* de un `null` (`NullPointerException`).
- El GC recoge objetos inalcanzables, pero sigue habiendo fugas: referencias olvidadas en colecciones de larga vida (salas terminadas que nunca se eliminan del repositorio en memoria, listeners nunca desregistrados).
- Recursión sin límite provoca `StackOverflowError`.

## Checklist de revisión

1. ¿Cada clase tiene una sola razón para cambiar?
2. ¿El dominio y los casos de uso están libres de imports de framework, red o base de datos?
3. ¿Las dependencias llegan por constructor y se conectan solo en `Main`?
4. ¿Hay cadenas `a.b().c().d()` que violen Demeter?
5. ¿Añadir una pieza, regla o comando nuevo obliga a modificar código existente (OCP)?
6. ¿Algún subtipo lanza `UnsupportedOperationException` o cambia el significado heredado (LSP)?
7. ¿Alguna clase implementa métodos que no usa (ISP)?
8. ¿Se expone estado interno mutable o hay efectos secundarios ocultos (contrato)?
9. ¿Hay `static` mutable, lógica duplicada o abstracciones no necesarias (DRY, YAGNI)?
10. ¿Cada adaptador se puede sustituir por un doble de prueba sin tocar el caso de uso?
