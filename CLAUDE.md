# RPR Logger

Logs Conan Exiles in-game chat to daily files. The Roleplay Redux (RPR) mod sends each chat message as an HTTP GET to a webhook, with the data in query params. This Quarkus app receives those calls and appends the messages to log files. It ships as a Windows native `.exe`, which users run next to an optional `config.txt`.

The project is being revived after sitting untouched since early 2023. Modernizing is welcome (Quarkus 3 / `jakarta.*`, newer Java, newer Gradle), but keep each upgrade in its own change, separate from feature work.

## Stack
Java 11, Quarkus 2.15.3 (RESTEasy Reactive, Scheduler, `javax.*` namespace), Gradle 7.5.1 wrapper.

## Commands
- Dev mode: `.\gradlew quarkusDev`
- Build (JVM): `.\gradlew build`
- Tests: `.\gradlew test`
- Native exe: `.\build-native.cmd` (needs GraalVM and VS 2022 Build Tools at the path hardcoded in the script)
- Smoke test (local mode, no `config.txt`):
  `curl "http://localhost:15194/rpr-webhook/local/local-instance?message=hi&sender=s&character=c&channel=Local"`
  Entries flush to disk every 30 s, so wait before checking the files.

## Layout (`src/main/java/eu/tw/`)
- `RprResource`: `GET /rpr-webhook/{server}/{secret}`, filters by character, enqueues.
- `Config`: reads `./config.txt` (`SECRET`, `ALL_RELEVANT`, `RELEVANT_CHARACTERS`). With no file it runs in local mode: secret `local-instance`, logs everything.
- `LogWriter`: drains the queue every 30 s into `./YYYY_M_D_rpr_chat.log` (text) and `./YYYY_M_D_rpr_chat.json` (JSON lines). Files go in `rpr.log-dir`, which defaults to the working directory.

## Hard constraints
- **The RPR contract is fixed.** It is a GET with query params `message`, `sender`, `character`, `radius`, `location`, `channel`. RPR is in maintenance mode, but the logger must stay compatible with it.
- **Tot!Chat webhook support is planned**, to sit alongside RPR without replacing it. Its payload format is still unknown, so research it before designing anything.
- **Output files are parsed by downstream tools.** Don't change their file names or line formats. Add new fields or formats as new files or opt-in only.
- **Existing user setups must keep working.** That covers their `config.txt` files, port `15194` and the `/rpr-webhook/...` URL.

## Known issues (remove an entry once it's fixed)
- Only the presence of `ALL_RELEVANT` is checked, so `ALL_RELEVANT=false` still turns it on.
- The queue is not flushed on shutdown, so up to 30 s of messages can be lost.
- `radius` and `location` are received but never written.

## Conventions
- **Testing:** write integration tests only (`@QuarkusTest` + RestAssured), and no unit tests. Cover the main flows (happy paths and auth rejection), but no special or edge cases. Tests check the log files actually written, not just the HTTP response. The `%test` profile turns the scheduler off and points `rpr.log-dir` at `build/test-logs`, so tests call `LogWriter.writeToFile()` themselves.
- Releases are built by hand today and uploaded to GitHub Releases. Bringing back an automated Windows native release workflow is planned; the old one was removed in commit `708c102`.
- `src/main/docker/` is leftover from the Quarkus template and isn't used for distribution.
