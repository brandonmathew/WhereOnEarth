# WhereOnEarth — clean-room GeoGuessr-style game, recreation plan (locked decisions)

**Name LOCKED (Brandon, 2026-12-03): WhereOnEarth.**
**Android package ID: `com.makoallc.whereonearth`.**
**Repo: github.com/brandonmathew/WhereOnEarth (public).**

Started 2026-12-03. Clean-room rebuild: our own code, our own scoring, NO
paywall-locked game modes, our own implementations of the server-sided parts.
Nothing copied from the decompiled APK (no code, assets, strings, or branding).

## Locked stack
- **Client:** Kotlin Android app (native; Google Maps + Street View SDK).
- **Backend:** Go, single monolith (REST + WebSockets + matchmaking in one
  process) — forced by Render free's 750 instance-hours/workspace/month:
  one always-on service = 720–744 h/mo, the only configuration that fits.
- **Hosting:** Render free tier; UptimeRobot free (5-min checks) pings a
  health endpoint to prevent the 15-min idle spin-down.
- **Database:** Neon free Postgres (1 GB storage, 100 CU-hours/mo, scale to
  zero after 5 min). Connection pool MUST close idle connections so Neon's
  compute can sleep; an always-open pool at 0.25 CU would burn ~186
  CU-hours/mo and get suspended.
- **Code:** GitHub PUBLIC repo (account brandonmathew, connection verified
  2026-12-03), coding + GitHub best practices throughout.
- **Still needed from Brandon:** his own Google Maps API key (billing
  enabled) for Street View. (Game name was the other open item — locked
  2026-12-03: WhereOnEarth, see header.)

## Repo practices (Brandon's established workflow)
- Monorepo: `android/` (Kotlin client), `backend/` (Go), `docs/`.
- One GitHub issue per feature; one branch per issue; PRs into `beta`;
  Brandon tests on his phone before anything is called done; `beta` → `main`
  when stable; version tags on `main` = stable releases.
- Conventional Commits; README, CONTRIBUTING, issue/PR templates,
  .gitignore; KDoc on public Kotlin APIs, godoc on exported Go symbols;
  comments explain why, not what.
- CI (GitHub Actions): Android build + unit tests + lint; Go build, vet,
  test. No merge on red CI.
- Semantic versioning; Android versionCode increments monotonically (the
  updater depends on it).

## Auto-update system (locked requirement, Brandon 2026-12-03)
The game updates itself. It must NOT use Android DownloadManager — the APK
is downloaded by the app itself, in the background.

- **Check:** on app launch and periodically (WorkManager), query the GitHub
  Releases API for the repo. Stable channel = latest full release; Beta
  channel = latest prerelease (channel selectable in Settings, like
  Brandon's other apps). Compare release versionCode against installed.
- **Download:** in-app downloader (OkHttp) to app-private storage, with
  progress shown in the app and a notification; resumable via HTTP Range;
  runs in the background, survives leaving the game screen.
- **Verify before install:** SHA-256 of the downloaded APK must match the
  checksum published with the release; updates must be signed with the same
  signing key as the installed app (one key for all releases, kept safe) —
  Android enforces this, and the app checks the hash itself first.
- **Install:** hand the verified APK to Android's package installer via a
  FileProvider content URI; the user taps once to confirm (Android requires
  user confirmation for sideloaded updates — no silent installs without
  device-owner status). Requires the REQUEST_INSTALL_PACKAGES permission.
- **UX:** "Update available" prompt with changelog from the release notes;
  download happens in the background first, so the prompt-to-install step is
  instant once the download finishes. Skip-this-version option.

## Crash handler (locked requirement, Brandon 2026-12-03)
Client and backend both. A crash must never be a silent dead end.

**Android client:**
- A custom default uncaught-exception handler installed at app start
  (Application.onCreate, before anything else). On a fatal crash it writes
  a crash report to app-private storage — full stack trace, app version /
  versionCode, device model, Android version, timestamp, and the last
  screen/action context — then lets the app terminate cleanly.
- On the NEXT launch, the app detects the saved report and shows a proper
  crash screen: plain-language "the game crashed" message, buttons to
  restart the game, view/copy the report, and send it. Nothing is uploaded
  silently: sending happens only when the user taps send (or via an opt-in
  auto-send toggle in Settings, off by default).
- Sent reports go to our own backend (`POST /crashes`, stored in Neon), not
  a third-party crash service. Offline: the report stays on the device
  until the user sends or deletes it.
- Non-fatal errors in risky operations are caught and logged locally with
  context, not swallowed silently.

**Library candidate evaluated (Brandon linked it 2026-12-03):**
Bhuvaneshw/CrashHandler (JitPack, Kotlin/Java Android library) — installs a
default uncaught-exception handler, appends formatted stack traces +
last-crash time to a persistent log file until cleared, ships a default
crash activity plus custom-activity support (incl. Compose), restart-after-
crash callback, thread-specific handlers, pluggable formatter/logger.
Feature-wise it matches the design above. BUT its license is **GPL-3.0**:
shipping it inside the game would require the whole game to be GPL-3.0
(copyleft). DECISION LOCKED (Brandon, 2026-12-03): write our OWN crash handler; the
library serves only as a feature checklist (persistent log file, last-crash
timestamp, crash screen, restart, custom UI) — no library code used, no
GPL encumbrance. (Library was evaluated by reading README/source only; not
built or run.)

**Go backend:**
- Panic-recovery middleware on every HTTP route and WebSocket handler: a
  panic returns a clean 500 to that one client and is logged with a stack
  trace; it never takes the monolith (or other players' live games) down.
- Structured error logging throughout; `/health` endpoint doubles as the
  UptimeRobot target.

## Build order (from earlier discussion)
1. Playable core: Street View pano + guess map + 5 rounds + our scoring +
   result screen; Move / No Move / NMPZ selectable (the
   forbidMoving/forbidRotating/forbidZooming model).
2. Our location pool v1, Country Streaks, Daily Challenge (local/server
   seeded).
3. Accounts + leaderboards on the Go/Neon backend; then multiplayer
   (Duels, Battle Royale) if Brandon wants them.

Scoring: ours to design (classic-style exponential distance falloff,
5,000/round max was the reference point discussed — final formula is a
design decision for stage 1, not copied code).
