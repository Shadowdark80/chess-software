# frontend · Gambito

Aplicación web de `chess-software`, hecha con React + Vite en JavaScript. Desde ella se puede:
- Elegir un nombre.
- Crear una sala o unirse a una con un código de 5 letras.
- Jugar la partida en un tablero interactivo.
- Rendirse.
- Consultar el historial de partidas terminadas y reproducirlas movimiento a movimiento.

Tiene tema oscuro (por defecto) y claro, y se adapta a pantallas de móvil.

## Arquitectura hexagonal ligera

La estructura es la misma que la del backend: `architecture` (lo que el sistema sabe hacer, sin conocer el exterior) e `infrastructure` (lo que conecta con el mundo real).

```
src
├── main.jsx                          raíz de composición: elige los adaptadores y los inyecta
├── architecture/                     no importa nada de infrastructure ni de ui
│   ├── domain/                       funciones puras: tablero, notación, estado de la partida
│   │   ├── board.js                  parseBoard, toApiBoard, initialBoard, applyMove, boardAfter, squaresFor, capturedPieces
│   │   ├── notation.js               glifos, nombres, pares de movimientos, texto del resultado
│   │   ├── status.js                 qué dice el aviso de estado (tu turno, has ganado…)
│   │   └── domain.test.js
│   ├── ports/                        contratos documentados con JSDoc
│   │   ├── GameServicePort.js        game-service: create, get, move, resign
│   │   ├── RoomServicePort.js        salas: create, join, find, listWaiting
│   │   ├── PlayerIdentityPort.js     jugador de la pestaña: current, register, forget
│   │   └── HistoryPort.js            partidas terminadas: save, list, get
│   └── application/                  casos de uso de interacción; solo conocen los puertos
│       ├── playerUseCases.js         entrar con un nombre, salir
│       ├── roomUseCases.js           crear sala, unirse con código, salas abiertas
│       ├── gameUseCases.js           cargar, mover y rendirse; archiva la partida al terminar
│       ├── historyUseCases.js        listar y reproducir partidas
│       └── application.test.js
├── infrastructure/
│   └── adapters/                     implementaciones de los puertos
│       ├── http/GameHttpAdapter.js   game-service real, vía /api/games (relativo)
│       ├── mock/MockGameAdapter.js   doble en memoria de game-service (tests y modo demo)
│       ├── local/                    LocalRoomAdapter, LocalHistoryAdapter, SessionPlayerAdapter, storageMap
│       ├── serviceError.js           error con el código de estado (400, 404, 409, 422, 503)
│       └── adapters.test.js
└── ui/                               adaptador de entrada: componentes y páginas React
    ├── App.jsx, servicesContext.js
    ├── hooks/                        useHashRoute, usePolling, useTheme, toastContext
    ├── components/                   Board, PlayerCard, MoveList, StatusBanner, ConfirmButton, Header, ToastProvider
    ├── pages/                        Welcome, Home, Room, Game, History, Replay
    └── styles/global.css             tokens de diseño (variables CSS) y estilos
```

Las dependencias van en un solo sentido:

| Carpeta | Puede importar |
|---|---|
| `architecture/domain` | nada |
| `architecture/application` | `domain` y `ports` |
| `infrastructure/adapters` | `architecture` |
| `ui` | `architecture` (dominio para pintar; los casos de uso le llegan por `servicesContext`) |
| `main.jsx` | todo: es el único que crea adaptadores |

- La interfaz nunca construye peticiones de red: llama a los casos de uso, que hablan con los puertos.
- El adaptador de comunicación se sustituye por un doble sin tocar nada más: con `VITE_USE_MOCK=true` se usa `MockGameAdapter`, y los tests usan los mismos dobles.

### Servicios que aún no existen

`room-service`, `user-service` y `history-service` todavía no están hechos. Mientras tanto, sus puertos tienen adaptadores locales:

| Puerto | Adaptador actual | Comportamiento |
|---|---|---|
| `RoomServicePort` | `LocalRoomAdapter` | Las salas se guardan en `localStorage`, que comparten todas las pestañas del navegador. Al unirse el rival, crea la partida en game-service (anfitrión con blancas), igual que hará room-service |
| `PlayerIdentityPort` | `SessionPlayerAdapter` | Nombre e id en `sessionStorage`, así que **cada pestaña es un jugador distinto** |
| `HistoryPort` | `LocalHistoryAdapter` | Guarda las partidas terminadas que ha visto este navegador |

Cuando existan esos servicios, basta con escribir sus adaptadores HTTP en `src/infrastructure/adapters/http/` y cambiarlos en `main.jsx`: ni los casos de uso ni la interfaz se tocan.

La partida se actualiza consultando `GET /api/games/{id}` cada segundo (polling), hasta que exista `realtime-service` con WebSocket.

## Ejecución

Requisitos: Node.js 20 o superior.

```bash
npm install
cp .env.example .env        # opcional
```

**Con el backend.** Arranca primero `backend/game-service` (por defecto en el puerto 8080) y después:

```bash
npm run dev                 # http://localhost:5173
```

Vite redirige `/api` a `VITE_API_TARGET`, así que no hay problemas de CORS. En producción esa redirección la hace nginx.

**Sin backend (modo demo).** Las partidas se simulan en el navegador y no se validan las reglas del ajedrez:

```bash
VITE_USE_MOCK=true npm run dev            # bash
$env:VITE_USE_MOCK="true"; npm run dev    # PowerShell
```

### Simular dos jugadores

1. Abre `http://localhost:5173`, escribe un nombre y pulsa **Crear sala nueva**. Verás el código.
2. Abre **otra pestaña** con la misma dirección, escribe otro nombre y únete con el código, o pulsa *Unirse* en la lista de salas abiertas.
3. La primera pestaña juega con blancas y la segunda con negras, con el tablero girado. Para mover, pulsa una pieza tuya y luego la casilla de destino.

## Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `VITE_API_TARGET` | `http://localhost:8080` | Destino del proxy de `/api` en desarrollo |
| `VITE_USE_MOCK` | `false` | `true` usa el doble en memoria en lugar de game-service |

## Scripts

| Comando | Qué hace |
|---|---|
| `npm run dev` | Servidor de desarrollo |
| `npm test` | Tests de Vitest: dominio, adaptadores y casos de uso con dobles |
| `npm run lint` | ESLint |
| `npm run build` | Compila en `dist/` |

## Docker

```bash
docker build -t chess-frontend .
docker run -p 3000:80 chess-frontend
```

La imagen compila con Node y sirve `dist/` con nginx, con *fallback* a `index.html`.

## Diseño

- **Paleta:** tinta oscura con acento champán, y tablero marfil y verde salvia. Todo está definido como variables CSS en `global.css`, con un tema claro alternativo que respeta `prefers-color-scheme`.
- **Tipografía:** Inter, con las fuentes del sistema como respaldo.
- **Piezas:** glifos Unicode en su variante de texto, con contorno y sombra.
- **Tablero:** se gira cuando juegas con negras. Marca la casilla seleccionada y el último movimiento, y muestra las coordenadas en los bordes.
- **Accesibilidad:** cada casilla es un botón con su nombre y su pieza, el foco es visible y se respeta `prefers-reduced-motion`.
- **Sin diálogos del navegador:** la confirmación para rendirse aparece dentro de la página.
