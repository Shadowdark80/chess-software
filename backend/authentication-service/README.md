# authentication-service

Microservice with the **accounts** of `chess-software`: it stores each player's credentials (never the password, only a hash), checks them on login and gives out signed tokens that say who the player is.

It has a single responsibility (SRP). The public profile (id and username) belongs to `player-service`: when an account is created, this service asks `player-service` to create the profile and keeps only its id.

## Hexagonal architecture

```
software.ulpgc.chess.authentication
├── Main                              composition: picks adapters from the environment and starts
├── architecture                      standard Java only, knows no HTTP, database or cryptography
│   ├── model                         Credential, Password, Player, Session
│   ├── domain                        AuthenticationUseCase (use case)
│   ├── ports
│   │   ├── in                        AuthenticationService
│   │   └── out                       CredentialRepositoryPort, PlayerDirectoryPort,
│   │                                 PasswordHasher, TokenIssuer
│   └── dtos                          CredentialsRequest, SessionResponse, PlayerDto, MeResponse, ErrorResponse
└── infrastructure/adapters
    ├── http                          AuthenticationHttpServer, AuthenticationController, ErrorHandler (Javalin + Gson)
    ├── persistence                   JdbcCredentialRepository (PostgreSQL), InMemoryCredentialRepository,
    │                                 Database, SchemaMigration
    ├── player                        HttpPlayerDirectory (client of player-service)
    └── security                      Pbkdf2PasswordHasher, JwtTokenIssuer
```

- Dependencies go from `infrastructure` to `architecture`, never the other way round.
- The use case talks to four output ports, so hashing, tokens, the database and player-service can each be replaced: the tests use an in-memory repository and a lambda as player-service.

## HTTP contract

All routes accept and return JSON. nginx forwards `/api/auth` to this service without rewriting the path.

| Method | Route | Body / header | Response |
|---|---|---|---|
| POST | `/api/auth/register` | `{"username":"Ana","password":"correct-horse"}` | 201 + session |
| POST | `/api/auth/login` | `{"username":"Ana","password":"correct-horse"}` | 200 + session |
| GET | `/api/auth/me` | `Authorization: Bearer <token>` | 200 `{"playerId":"…","username":"Ana"}` |
| GET | `/health` | | 200 `{"status":"UP"}` |

Session:

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI…",
  "player": {"id": "4f6c2c8e-6f7b-4c51-9a55-2f0b7d3f9e10", "username": "Ana"}
}
```

### Errors

Every error returns `{"status": <code>, "message": "<reason>"}`, translated in one place (`ErrorHandler`) from standard Java exceptions:

| Code | When | Exception |
|---|---|---|
| 400 | Missing field, empty or malformed JSON, invalid username, password shorter than 8 or longer than 64 characters | `NullPointerException`, `JsonParseException`, `IllegalArgumentException` |
| 401 | Wrong username or password (same message for both), missing, tampered or expired token | `SecurityException` |
| 409 | The username is already registered | `IllegalStateException` |
| 502 | player-service does not answer | `UncheckedIOException` |
| 500 | Unexpected error (the message is not shown) | any other |

## Security decisions

- **Passwords are never stored.** Only a PBKDF2-HMAC-SHA256 hash, with a random 16-byte salt per password and 210,000 iterations (the OWASP recommendation), stored as `pbkdf2-sha256$iterations$salt$hash`. Since the number of iterations is stored, it can be raised later without breaking old accounts.
- **Constant-time comparison** (`MessageDigest.isEqual`), so the time of a check does not reveal how much of the hash matched.
- **No hints for attackers:** a wrong password and an unknown username get the same 401 message.
- **Nothing sensitive in logs or answers:** `Password`, `Credential` and `CredentialsRequest` hide the password or hash in `toString`, and no response includes the hash. A 500 answer does not show the internal message.
- **Tokens:** JSON Web Tokens signed with HMAC-SHA256 (HS256), with claims `sub` (player id), `username`, `iat` and `exp`. They are built with the JDK's `Mac` and Gson, so no extra library is needed. A token is rejected if its header is not HS256, its signature does not match or it has expired.
- **The signing key comes from `TOKEN_SECRET`.** The service does not start without it, or if it has fewer than 32 bytes.
- **Who checks the tokens:** game-service verifies them on its own with the same `TOKEN_SECRET`, without calling this service on each move.
- **Registration order:** the account is checked locally first, then player-service creates the profile, and only then is the credential stored. If player-service answers 409 or does not answer, no credential is stored.

Known limits: there is no limit on login attempts, no way to log out before the token expires (tokens are not stored) and no password change yet. Players created in player-service before this service existed (from v1.1.0) cannot get a password for the same username.

## Persistence

If `DB_URL` is set, PostgreSQL is used through `JdbcCredentialRepository`. The schema is in `src/main/resources/db/V1__create_credentials.sql` and is applied on start-up.

| Table | Columns |
|---|---|
| `credentials` | `player_id` (UUID, PK, the id in player-service), `username`, `username_lower` (unique), `password_hash`, `created_at` |

If `DB_URL` is not set, the service uses `InMemoryCredentialRepository` (development only; data is lost on restart).

## Configuration (environment variables)

| Variable | Default | Use |
|---|---|---|
| `PORT` | `8082` | HTTP port |
| `DB_URL` | (empty: in memory) | e.g. `jdbc:postgresql://auth-db:5432/credentials` |
| `DB_USER` / `DB_PASSWORD` | empty | Database credentials |
| `PLAYER_SERVICE_URL` | `http://localhost:8081` | Where player-service is |
| `TOKEN_SECRET` | **required** | Key that signs the tokens, at least 32 random characters |
| `TOKEN_TTL_MINUTES` | `120` | How long a token is valid |

## Running

Requirements: JDK 26 and Maven 3.9. To run it from IntelliJ, set `TOKEN_SECRET` (and `PLAYER_SERVICE_URL` if player-service is not on port 8081) in the run configuration.

```bash
mvn test                                   # tests + coverage report in target/site/jacoco
mvn package -DskipTests                    # builds target/authentication-service.jar
java -jar target/authentication-service.jar
```

In the full deployment, the root `docker-compose.yml` starts it with its own `auth-db` database, after player-service, behind nginx.

## Verification

32 JUnit 5 tests in `src/test/java`, with the same package structure as the code:
- The model: password length, hidden passwords and hashes, the username rule.
- The use case with in-memory doubles: registration, duplicates, invalid data, player-service down or answering 409 (no credential is left), login, same answer for wrong password and unknown user, invalid tokens.
- PBKDF2 hashing (random salt, stored iterations, malformed hashes) and tokens (expired, tampered, wrong key, malformed, short secret).
- Both repositories, including persistence after a restart and the unique index.
- The player-service client against a fake player-service (Javalin on a random port), including an unreachable one.
- The HTTP API end to end with every route and every error code.

JaCoCo coverage: 92 % of lines (only `Main` and a few defensive lines are left out). Highest cyclomatic complexity per method, measured with PMD: 3.
