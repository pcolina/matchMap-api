# Tasks

## 1. Compose port mapping

- [x] 1.1 Change the `api` port mapping in `infra/docker/docker-compose.yml` to `"${API_PORT:-8080}:8080"`, then verify manually with `docker compose -f infra/docker/docker-compose.yml config` that the mapping shows `8080:8080` when `API_PORT` is unset and `8081:8080` when `API_PORT=8081` (manual check, design.md D4; no automated test).
- [x] 1.2 Verify manually that with `API_PORT=8081` the API is published on host port `8081` and not `8080`, by running `docker compose ps` and checking the published ports (manual check, design.md D4; no automated test).

## 2. Configuration and documentation

- [x] 2.1 Add `API_PORT=8080` to `infra/docker/.env.example` and verify with `docker compose -f infra/docker/docker-compose.yml config` that the example value is the one applied.
- [x] 2.2 Add the `API_PORT` row to the configuration table in `README.md` and update the `port is already allocated` troubleshooting row so it no longer says the `8080` port is fixed; verify by reading the README table and by running the commands it documents.

## 3. Integration check

- [x] 3.1 Run `docker compose -f infra/docker/docker-compose.yml up -d --build` with `API_PORT` unset, verify `GET http://localhost:8080/actuator/health` returns `UP`, then run it with `API_PORT=8081` and verify `GET http://localhost:8081/actuator/health` returns `UP` and port `8080` is not published.

## Workflow follow-up

- Archive the change after the user approves the implementation.
- Run `.\gradlew.bat check` in the pull request workflow after archiving, and list the summary in the pull request description.
- Open the pull request to `main` from the `make-api-port-configurable` branch, with `Closes` omitted because there is no issue.
