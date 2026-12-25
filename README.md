# Nexora

Nexora is an AI-powered enterprise operations platform featuring multi-agent orchestration, intelligent workflow automation, project and task management, and voice-enabled AI assistance.

## Run the backend

You need Java 21. Maven is downloaded automatically on the first run.

From the `backend` folder in PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

When it is running, <http://localhost:8080/actuator/health> shows `UP`. Press `Ctrl+C` to stop it.

On Linux or macOS, use `./mvnw` instead of `.\mvnw.cmd`.

## Documentation

- [Architecture](docs/architecture/architecture.md)
