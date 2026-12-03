# Contributing

## Workflow (this is the house style, please follow it)

1. **One GitHub issue per feature or fix.** Describe the user-visible
   behaviour first, then the approach.
2. **One branch per issue**, named `issue-<number>-<short-slug>`, created
   from `beta`.
3. **Pull requests go into `beta`**, never straight into `main`.
4. **A change is not done until it is tested on a real phone** (Android) or
   against the deployed backend. CI green is necessary, not sufficient.
5. `beta` is promoted to `main` when stable. Version tags on `main`
   (`vX.Y.Z`) are the stable releases and feed the in-app updater.

## Commits

[Conventional Commits](https://www.conventionalcommits.org/):
`feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `ci:`, `chore:`.
Keep each commit one logical change, with a body explaining *why* when the
reason is not obvious from the diff.

## Code

- Kotlin: KDoc on public APIs. Go: godoc comments on exported symbols.
- Comments explain **why**, not what the code already says.
- No secrets in the repo, ever: API keys live in `local.properties`,
  environment variables, or GitHub Actions secrets.
- Every user-facing change ships with a test where a test makes sense
  (scoring math and update logic are pure and must stay unit-tested).

## Releases and the updater

- Bump `versionName` (semver) and `versionCode` (monotonic) together.
- Attach the release APK and a `<apk>.sha256` checksum file to the GitHub
  release; the in-app updater verifies the checksum before installing.
- All releases are signed with the one project signing key. If the key
  changes, in-place updates break — treat the key as irreplaceable.
