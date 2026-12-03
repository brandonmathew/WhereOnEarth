# WhereOnEarth backend

A single Go process: REST API + game WebSockets + matchmaking, backed by
Neon Postgres. It is a monolith on purpose — the free Render tier fits
exactly one always-on service (see `../docs/PLAN.md`).

## Run locally

```bash
go run .            # listens on :8080, or $PORT if set
go test ./...
go vet ./...
```

## Endpoints (so far)

| Route | Purpose |
| --- | --- |
| `GET /health` | Keep-alive / health check. Must never touch the database, so Neon can sleep. |
| `POST /crashes` | Crash reports the player chose to send from the in-game crash screen. |

## Environment

| Variable | Meaning |
| --- | --- |
| `PORT` | Listen port (Render sets this automatically). |
| `DATABASE_URL` | Neon Postgres connection string (added with the accounts/leaderboard work). The connection pool must close idle connections so Neon's compute can scale to zero. |
