# Nexora

Nexora is an AI-powered enterprise operations platform featuring multi-agent orchestration, intelligent workflow automation, project and task management, and voice-enabled AI assistance.

## Run the backend

You need Java 21. Maven is downloaded automatically on the first run.

Run these from the `backend` folder in PowerShell.

### Tests

```powershell
.\mvnw.cmd test
```

Tests start their own temporary PostgreSQL, so they need no database setup. On
Windows they need the Microsoft Visual C++ runtime.

### Application

The `dev` profile connects to a Supabase development database. Set these
environment variables first, and never commit their values:

| Variable | Value |
| --- | --- |
| `NEXORA_DB_URL` | `jdbc:postgresql://<host>:5432/postgres?sslmode=require` |
| `NEXORA_DB_USERNAME` | The session pooler user |
| `NEXORA_DB_PASSWORD` | The database password |
| `NEXORA_AUTH_ISSUER` | `https://<project>.supabase.co/auth/v1` |

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Flyway creates or updates the tables in the `nexora` schema at startup. When the
application is running, <http://localhost:8080/actuator/health> shows `UP`. Press
`Ctrl+C` to stop it.

### Sign-in

Supabase Auth signs people in. Every request except the health check needs its
access token in an `Authorization: Bearer <token>` header.

| Request | Result |
| --- | --- |
| `POST /api/me` | Registers the signed-in person in Nexora. Safe to repeat. |
| `GET /api/me` | Returns their profile, or 404 if they are not registered. |

On Linux or macOS, use `./mvnw` instead of `.\mvnw.cmd`.

## Documentation

- [Architecture](docs/architecture/architecture.md)
