# Design

## Context

`infra/docker/docker-compose.yml` publishes the `api` service with the literal mapping `"8080:8080"`. PostGIS already uses `"${POSTGRES_PORT:-5432}:5432"`, and `infra/docker/.env` is read by Compose automatically. See proposal.md for the motivation.

The MVP runs locally on Windows through Docker Compose. The API listens on port `8080` inside the container, and the `Dockerfile` `EXPOSE 8080` is informational only.

## Goals / Non-Goals

**Goals:**
- Let the developer choose the host port of the API through `API_PORT` in `infra/docker/.env`.
- Keep the default identical to today (`8080`), so no existing workflow breaks.

**Non-Goals:**
- Changing the container port, the Spring `server.port` setting or the `Dockerfile`.
- Changing the port used by `bootTestRun` or by tests.

## Decisions

**D1. Use a Compose variable with a default, not a hard-coded second file.**
`ports` becomes `"${API_PORT:-8080}:8080"`. This follows the existing `POSTGRES_PORT` pattern and needs no extra file. Alternative considered: a fixed `8081:8080` in the tracked compose file. Rejected because it changes the default for every developer.

**D2. Document the variable in `.env.example` with its default value.**
`API_PORT=8080` is added to `infra/docker/.env.example`, so developers copying it see the option. The value is the same as the Compose default, so copying the example does not change behaviour. Alternative considered: leave it out of the example and document only the Compose default. Rejected because it hides the option.

**D3. Documentation updates are limited to the places that name the port.**
In `README.md`: the configuration table gets an `API_PORT` row, and the troubleshooting row about `port is already allocated` no longer says the `8080` port is fixed. Other references to `http://localhost:8080` stay as they are, because they describe the default.

**D4. Manual verification, recorded in the pull request.**
The compose change is verified manually, not by an automated test. The owner chose this option because it adds no dependency and no test harness. The checks are running `docker compose -f infra/docker/docker-compose.yml config` with and without `API_PORT` set, and `GET http://localhost:<API_PORT>/actuator/health` after `up`. The command output goes in the pull request description. This is an explicit exception to the TDD rule in `CLAUDE.md` for this change only.

## Risks / Trade-offs

- [A developer sets `API_PORT` and keeps using `http://localhost:8080` in clients] → The README states that the URL follows `API_PORT`.
- [A developer copies `.env.example` into `.env` and changes `API_PORT` in the wrong file] → The variable is read from `infra/docker/.env` only, and the README says so.
- [Port conflict on the chosen value] → Docker reports `port is already allocated`, which the README troubleshooting already covers.

## Migration Plan

No migration. Developers who do nothing keep port `8080`. Rollback is reverting the compose line and the documentation.

## Open Questions

- Resolved: verification is manual and recorded in the pull request description (D4). No automated test is added for the compose mapping.
