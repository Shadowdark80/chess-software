# chess-software

Sistema de salas para jugar al ajedrez entre dos personas: proyecto de Ingeniería del Software II (ULPGC). Es una aplicación orientada a microservicios, con frontend y backend separados y arquitectura hexagonal en ambos.

| Parte | Carpeta | Documentación |
|---|---|---|
| Frontend (React + Vite) | `frontend/` | [frontend/README.md](frontend/README.md) |
| game-service: lógica del juego (Java 26 + Javalin + PostgreSQL) | `backend/game-service/` | [backend/game-service/README.md](backend/game-service/README.md) |
| Puerta de entrada y balanceo de carga | `nginx/nginx.conf` | este README |

```
navegador ──► nginx :80 ──┬─► frontend (nginx con los ficheros estáticos)
                          └─► /api/games ─► game-service (N réplicas) ─► game-db (PostgreSQL)
```

## Ejecución con Docker

Es la forma recomendada: no hace falta instalar Java, Maven, Node.js ni PostgreSQL, porque cada contenedor trae lo suyo.

### Requisitos

[Docker Desktop](https://www.docker.com/products/docker-desktop) con WSL 2 en Windows, o Docker Engine con el plugin Compose.

### Arrancar

```bash
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
# edita .env y pon tu propia contraseña en POSTGRES_PASSWORD
docker compose up --build -d
```

Abre **http://localhost**. Para jugar contra ti mismo, abre una segunda pestaña: cada pestaña es un jugador.

| Servicio | Qué es | Puerto en tu ordenador |
|---|---|---|
| `nginx` | Única puerta de entrada: `/` va al frontend y `/api/games` a game-service | `NGINX_PORT` (80) |
| `frontend` | La aplicación React compilada | ninguno (solo red interna) |
| `game-service` | Microservicio de partidas | ninguno |
| `game-db` | PostgreSQL propia de game-service, con el volumen `game-db-data` | ninguno |

Solo nginx publica un puerto. El resto se comunica por la red interna `chess`, usando el nombre de cada servicio como host.

### Varias réplicas (balanceo de carga)

```bash
docker compose up -d --scale game-service=3
```

nginx reparte las peticiones entre las réplicas por turnos (*round robin*) y detecta las nuevas en unos 10 segundos. Como las partidas se guardan en PostgreSQL y no en memoria, cualquier réplica puede atender a cualquier jugador. Si una réplica se cae, las demás siguen respondiendo.

### Comprobar la persistencia

1. Juega unos movimientos.
2. Reinicia el servicio:
   ```bash
   docker compose restart game-service
   ```
3. Recarga la partida en el navegador: los movimientos siguen ahí.

También puedes mirar directamente la base de datos:

```bash
docker compose exec game-db psql -U chess -d games -c "select id, status from games;"
```

### Ver logs, parar y borrar los datos

```bash
docker compose logs -f game-service   # logs de un servicio
docker compose down                   # para todo, conserva las partidas (volumen)
docker compose down -v                # para todo y BORRA la base de datos
```

Después de cambiar el código, vuelve a ejecutar `docker compose up --build -d`.

### Configuración (`.env`)

| Variable | Ejemplo | Uso |
|---|---|---|
| `NGINX_PORT` | `80` | Puerto del ordenador donde se abre la aplicación. Cámbialo si el 80 está ocupado |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `games` / `chess` / … | Base de datos de game-service |
| `HISTORY_SERVICE_URL` | vacío | Se rellenará cuando exista history-service |

El fichero `.env` está en `.gitignore`: las credenciales nunca se suben al repositorio.

## Desarrollo sin Docker

Cada parte se puede ejecutar por separado; los pasos están en su README. Para desarrollar es más cómodo, porque los cambios del frontend se ven al momento (necesita Node.js) y game-service se arranca desde IntelliJ (en memoria si no hay `DB_URL`).
