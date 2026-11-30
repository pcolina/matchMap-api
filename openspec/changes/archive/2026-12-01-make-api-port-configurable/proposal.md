# Proposal

## Why

The API is published on host port `8080` in `infra/docker/docker-compose.yml`, and that value is hard-coded. A developer whose machine already uses `8080` cannot run the local stack without editing a tracked file. `POSTGRES_PORT` already solves the same problem for PostGIS; the API port should work the same way.

Issue: none. The change is created by the repository owner, who may create changes without an issue (see `CLAUDE.md`, section 7).

## What Changes

- The host port of the `api` service in `infra/docker/docker-compose.yml` is read from a variable `API_PORT`, with default `8080`. The container port stays `8080`.
- `infra/docker/.env.example` gains `API_PORT=8080`, so the default is visible.
- `README.md` documents `API_PORT` in the configuration table and notes that the API URL follows it.
- Behaviour without `API_PORT` set is unchanged: the API is still published on `http://localhost:8080`.

No application code, API contract, database schema or migration changes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. This is local tooling configuration. No existing capability's requirements change, so the change sets `skip_specs: true` in its `.openspec.yaml`.

## Impact

- `infra/docker/docker-compose.yml`: parameterised host port for `api`.
- `infra/docker/.env.example`: new `API_PORT` entry.
- `README.md`: new row for `API_PORT` in the configuration table; the troubleshooting and Docker sections that say the API port is fixed are updated to match.
- Developers who already use `8080` need no change. Those who set `API_PORT` must use the new port in their URLs and in `GraphiQL`.
- Dependencies on the existing `service-health` capability: none changed, the health path stays `/actuator/health`.

## Out of scope

- Changing the container port or the `EXPOSE` line in `Dockerfile`.
- Making the port configurable when running `.\gradlew.bat bootTestRun` or in tests.
- Changing `POSTGRES_PORT` or any other port.
- Adding a port option to the CI or to any deployment (the MVP is local only).

## Depends on

- `service-health`: referenced only for the health URL, not modified.
