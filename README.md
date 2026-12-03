# WhereOnEarth

A clean-room street-view geography guessing game for Android.

You are dropped into a street-level panorama somewhere in the world. Explore
it, drop a pin on the map, and score points for how close you get.

WhereOnEarth is an original implementation: our own code, our own scoring,
and **no game modes locked behind a paywall**. It was designed from a
gameplay analysis of the genre, not from anyone else's source code or
assets.

## Stack

| Part | Tech |
| --- | --- |
| Android game | Kotlin, Jetpack Compose, Google Maps + Street View SDK |
| Backend | Go (single monolith: REST + WebSockets + matchmaking) |
| Hosting | Render (free tier), kept awake by UptimeRobot |
| Database | Neon Postgres (free tier) |

See [docs/PLAN.md](docs/PLAN.md) for the full locked design, including why
the backend must be a single always-on service on the free tiers.

## Features planned

- Classic games (5 rounds, Move / No Move / NMPZ rule sets)
- Country Streaks and a Daily Challenge
- Our own scoring (exponential distance falloff, 5,000 points per round max)
- Accounts and leaderboards, then multiplayer Duels and Battle Royale
- In-app auto-update: the game downloads new APKs itself in the background
  (never via Android DownloadManager), verifies SHA-256, then installs
- Built-in crash handler with a proper crash screen and user-sent reports

## Project layout

```text
android/   Kotlin Android app (package com.makoallc.whereonearth)
backend/   Go server (REST + WebSockets + matchmaking, one process)
docs/      Design documents
```

## Development

Workflow: one issue per feature, one branch per issue, pull requests into
`beta`, tested on a real phone before merge to `main`. See
[CONTRIBUTING.md](CONTRIBUTING.md).

## Setup notes

- The Android app needs a Google Maps API key (Street View). Put it in
  `android/local.properties` as `MAPS_API_KEY=...` (never commit a key).
- The backend reads `PORT` and (later) `DATABASE_URL` from the environment.

## License

License not yet chosen. All rights reserved until one is added.
