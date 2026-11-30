---
name: is2-java-funcional
description: Escribe o revisa código Java del proyecto de ajedrez usando bien lo funcional de IS2: lambdas, interfaces funcionales, closures, method references, forEach y Streams (y Optional como mónada).
---

# Java funcional (IS2)

Úsala al escribir o revisar código del proyecto `chess-software` que use lambdas, interfaces funcionales, closures, method references, `forEach`, Streams u `Optional`. Las reglas salen de los apuntes "Funciones, Lambdas, Closures y Method References en Java" y "Streams" de Ingeniería del Software II.

Idea central del temario: **una lambda es una notación; una función es una relación que, dada una entrada, produce una salida.** La programación funcional se centra en *qué transformar* y no en *qué pasos seguir*.

## 1. Lambdas e interfaces funcionales

- Una lambda no crea una clase ni un método nuevo: el compilador la traduce a una instancia de una **interfaz funcional** (un único método abstracto).
- Clase anónima, lambda con bloque y lambda de expresión son semánticamente lo mismo; elige la notación más corta que siga siendo legible.

```java
// Verboso (clase anónima)
MovementRule rook = new MovementRule() {
    @Override
    public boolean allows(Board board, Move move) {
        return move.fromSquare().sameFileOrRank(move.toSquare());
    }
};

// Igual, con lambda
MovementRule rook = (board, move) -> move.fromSquare().sameFileOrRank(move.toSquare());
```

- Anota tus interfaces funcionales propias con `@FunctionalInterface`: el compilador garantiza que solo tengan un método abstracto.
- **Antes de crear una interfaz nueva, usa las de `java.util.function`** si expresan lo mismo:

| Necesitas | Usa |
|---|---|
| Comprobar una condición | `Predicate<T>` / `BiPredicate<T,U>` |
| Transformar un valor | `Function<T,R>` / `BiFunction<T,U,R>` |
| Consumir sin devolver | `Consumer<T>` / `BiConsumer<T,U>` |
| Producir sin entrada | `Supplier<T>` |
| Operar sobre el mismo tipo | `UnaryOperator<T>` / `BinaryOperator<T>` |

Excepción: los **puertos** de la arquitectura hexagonal y los conceptos del dominio (`MovementRule`, `GameObserver`) merecen interfaz propia con nombre del dominio, aunque tengan un solo método. El nombre es parte del contrato.

```java
// MAL: reinventar Predicate
interface PieceChecker { boolean check(Piece p); }

// BIEN
Predicate<Piece> isWhite = p -> p.color() == PieceColor.WHITE;
```

## 2. forEach

`Iterable.forEach(Consumer<? super T>)` itera de forma declarativa sin bucle explícito. Úsalo para **acciones** (efectos) sobre cada elemento, no para calcular resultados: para eso están los Streams.

```java
// MAL: forEach para construir un resultado mutando una lista externa
List<Move> whiteMoves = new ArrayList<>();
game.moves().forEach(m -> { if (m.color() == PieceColor.WHITE) whiteMoves.add(m); });

// BIEN: transformación con Stream
List<Move> whiteMoves = game.moves().stream()
        .filter(m -> m.color() == PieceColor.WHITE)
        .toList();

// BIEN: forEach para una acción
observers.forEach(o -> o.onMoveRegistered(game, move));
```

## 3. Closures

Un closure es una función que **recuerda el entorno en el que fue creada**: la lambda captura variables externas. En Java solo puede capturar variables locales **final o efectivamente final** (no se reasignan después). Eso evita que la lambda vea valores que cambian y la hace predecible.

```java
// MAL: no compila, 'turn' cambia después de capturarla
PieceColor turn = game.turn();
Predicate<Move> isCurrentTurn = m -> m.color() == turn;
turn = turn.getOpposite();

// BIEN: capturar un valor que no cambia
PieceColor turn = game.turn();
Predicate<Move> isCurrentTurn = m -> m.color() == turn;
```

- No uses "trucos" para saltarte la regla (arrays de un elemento, `AtomicInteger` como contador dentro de una lambda). Si necesitas acumular, usa `reduce`, `count` o `collect`.
- Cuidado al capturar `this` o campos mutables: la lambda ve el estado actual del objeto, no una copia.

## 4. Method references

Notación aún más compacta cuando la lambda **solo llama a un método existente**. Cuatro formas:

| Forma | Ejemplo | Lambda equivalente |
|---|---|---|
| `Clase::metodoEstatico` | `Coordinates::parse` | `s -> Coordinates.parse(s)` |
| `objeto::metodoInstancia` (ligado) | `System.out::println` | `x -> System.out.println(x)` |
| `Clase::metodoInstancia` (no ligado) | `Move::color` | `m -> m.color()` |
| `Clase::new` | `ArrayList::new` | `() -> new ArrayList<>()` |

```java
// MAL: lambda que solo reenvía
games.forEach(g -> repository.save(g));
List<String> ids = games.stream().map(g -> g.id()).toList();

// BIEN
games.forEach(repository::save);
List<String> ids = games.stream().map(Game::id).toList();
```

Si la lambda hace algo más que llamar a un método (combina, compara con una constante...), déjala como lambda o extrae un método con nombre y referencia ese método.

## 5. Funciones puras y efectos secundarios

Por el principio de mínima sorpresa, las lambdas que se pasan a `filter`, `map`, `sorted`, `reduce` deben ser **puras**: mismo resultado para la misma entrada y sin modificar nada externo. Los efectos (imprimir, guardar, notificar) van solo en operaciones terminales como `forEach`, o fuera del Stream.

El dominio del proyecto ya es inmutable (`Board.applyMove` y `Game.registerMove` devuelven una instancia nueva): las funciones que transforman partidas deben seguir ese estilo.

```java
// MAL: map con efecto secundario
games.stream().map(g -> { repository.save(g); return g.id(); }).toList();

// BIEN
games.forEach(repository::save);
List<String> ids = games.stream().map(Game::id).toList();
```

## 6. Streams

Un Stream **no almacena datos**: es una secuencia de elementos sobre la que se encadena un *pipeline*.

- **Creación**: `coleccion.stream()`, `Arrays.stream(array)`, `Stream.of(a, b)`, infinitos con `Stream.iterate` / `Stream.generate` (siempre con `limit` o una condición de corte).
- **Intermedias** (devuelven otro Stream, perezosas): `filter`, `map`, `flatMap` (aplana un Stream de Streams), `sorted`, `distinct`.
- **Terminales** (producen el resultado y cierran el Stream): `reduce`, `forEach`, `collect`, `count`.
- Un Stream solo se consume una vez.

```java
// MAL: bucle imperativo con estado mutable
int captured = 0;
for (Move m : game.moves()) {
    if (m.isCapture()) captured++;
}

// BIEN
long captured = game.moves().stream().filter(Move::isCapture).count();

// Notación algebraica de la partida, separada por comas
String pgn = game.moves().stream()
        .map(Move::toAlgebraic)
        .collect(Collectors.joining(","));

// flatMap: todas las casillas destino posibles de todas las piezas blancas
List<Coordinates> targets = board.piecesOf(PieceColor.WHITE).stream()
        .flatMap(square -> rules.reachableFrom(board, square).stream())
        .distinct()
        .toList();
```

### Streams de primitivos

Para números usa `IntStream`, `LongStream`, `DoubleStream`: evitan el *autoboxing* y tienen `sum`, `average`, `min`, `max`. Convierte a `Stream<Integer>` con `boxed()` solo cuando lo necesites.

```java
// MAL: boxing innecesario
int total = moves.stream().map(Move::durationSeconds).reduce(0, Integer::sum);

// BIEN
int total = moves.stream().mapToInt(Move::durationSeconds).sum();

// Recorrer las 8 filas del tablero
IntStream.rangeClosed(1, 8).forEach(row -> ...);
```

### Streams paralelos

`parallelStream()` reparte el trabajo entre núcleos y solo compensa en operaciones **computacionalmente intensivas** sobre muchos datos. No lo uses para colecciones pequeñas (las 32 piezas, el historial de una partida) ni con lambdas que tengan efectos secundarios o estado compartido.

## 7. Optional como mónada (complemento al temario)

Los apuntes de Teoría no tratan las mónadas; esta sección es un complemento coherente con lo anterior. `Optional<T>` (igual que `Stream<T>`) se comporta como una mónada: envuelve un valor que puede faltar y permite encadenar transformaciones con `map` / `flatMap` sin comprobar `null` a mano. El proyecto ya lo usa en `Board.getPieceAt` y `GameRepositoryPort.findById`.

```java
// MAL: tratar Optional como un null con más pasos
Optional<Game> og = repository.findById(id);
if (og.isPresent()) {
    Game g = og.get();
    if (g.getBlackPlayer().isPresent()) {
        return g.getBlackPlayer().get().name();
    }
}
return "Esperando rival";

// BIEN: encadenar
return repository.findById(id)
        .flatMap(Game::getBlackPlayer)
        .map(User::name)
        .orElse("Esperando rival");

// Error de dominio si no existe (requisito de gestión de errores del proyecto)
Game game = repository.findById(id)
        .orElseThrow(() -> new GameNotFoundException(id));
```

Reglas: no llames a `get()` sin comprobar; usa `Optional` como tipo de retorno, no como atributo ni como parámetro; usa `map` si la función devuelve un valor normal y `flatMap` si devuelve otro `Optional`.

## Checklist de revisión

1. ¿Hay clases anónimas que podrían ser lambdas, o lambdas que podrían ser method references?
2. ¿Se ha creado una interfaz que ya existe en `java.util.function` (salvo puertos y conceptos de dominio)?
3. ¿Alguna lambda de `filter`/`map`/`reduce` modifica estado externo?
4. ¿Se usa `forEach` para construir resultados en vez de `collect`/`toList`/`count`?
5. ¿Se esquiva la regla de efectivamente final con arrays o atómicos?
6. ¿Se hace boxing innecesario donde cabe un `IntStream`?
7. ¿Hay `parallelStream()` sin justificación de rendimiento?
8. ¿Hay `Optional.get()` sin comprobar o cadenas de `isPresent()` que deberían ser `map`/`flatMap`/`orElse`?
