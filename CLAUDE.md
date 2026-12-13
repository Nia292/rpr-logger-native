# RPR Logger

Logs Conan Exiles in-game chat to daily files. Two chat mods send each message to a webhook: Roleplay Redux (RPR) as an HTTP GET with query params, Tot!Chat as an HTTP POST with a JSON body. This Quarkus app receives both and appends the messages to the same log files. It ships as a Windows native `.exe`, which users run next to an optional `config.txt`.

Keep dependency or toolchain upgrades in their own commits, separate from feature work.

## Stack
Java 25, Quarkus 4.0 (Quarkus REST, Scheduler, Jackson 3 `tools.jackson.*`, `jakarta.*`), Gradle 9.8 wrapper. GraalVM CE 25 is both the JDK and the native-image builder.

## Commands
Set `JAVA_HOME` (and `GRAALVM_HOME` for native builds) to a GraalVM CE 25 install first.
- Dev mode: `.\gradlew quarkusDev`
- Build (JVM): `.\gradlew build`
- Tests: `.\gradlew test`. The coverage report is written to `build/jacoco-report/index.html`.
- Native exe: `.\build-native.cmd` builds `build\rpr-logger-1-runner.exe`. It needs VS 2022 Build Tools with the C++ workload, which native-image finds by itself. If that detection fails, run the script from the "x64 Native Tools Command Prompt for VS 2022".
- Smoke test (local mode, no `config.txt`):
  `curl "http://localhost:15194/rpr-webhook/local/local-instance?message=hi&sender=s&character=c&channel=Local"`
  `curl -X POST http://localhost:15194/tot-chat -H "Content-Type: text/plain; charset=utf-8" -H "X-TW-Server: local" -H "X-TW-Secretkey: local-instance" -d "{\"sender\":\"s\",\"channel\":\"Local\",\"content\":\"hi\",\"charname\":\"c\",\"utc\":\"1700000000\"}"`
  Entries flush to disk every 30 s, so wait before checking the files.

## Layout (`src/main/java/eu/tw/`)
- `RprResource`: `GET /rpr-webhook/{server}/{secret}`, filters by character, enqueues.
- `TotChatResource`: `POST /tot-chat` with a `TotChatMessage` JSON body. Maps it onto a `LogEntry` (`content` → message, `charname` → character, `utc` → time) and then works like `RprResource`.
- `Config`: reads the file named by `rpr.config-file` (default `./config.txt`), with keys `SECRET`, `ALL_RELEVANT`, `RELEVANT_CHARACTERS`. With no file it runs in local mode: secret `local-instance`, logs everything.
- `LogWriter`: drains the queue every `rpr.flush-interval` (30 s) into `YYYY_M_D_rpr_chat.log` (text) and `YYYY_M_D_rpr_chat.json` (JSON lines). Files go in `rpr.log-dir`, which defaults to the working directory.

## Hard constraints
- **The RPR contract is fixed.** It is a GET with query params `message`, `sender`, `character`, `radius`, `location`, `channel`. RPR is in maintenance mode, but the logger must stay compatible with it.
- **The Tot!Chat contract** sits alongside RPR without replacing it. It is a POST with a JSON body of string fields `guid`, `sender`, `channel`, `content`, `charname`, `range`, `language`, `utc`, which users paste into Tot!Chat's webhook settings as a template. Tot!Chat sends it as `Content-Type: text/plain; charset=utf-8`, so the endpoint accepts any content type and parses the body itself. The server name comes in the `X-TW-Server` header and the secret in `X-TW-Secretkey`, both added by the user in Tot!Chat's webhook settings. A wrong secret gets `401` and an unreadable body gets `400`. Real traffic (captured Dec 2026) shows that `sender` and `channel` are numeric IDs, not names, `range` is a word such as `Say`, and `utc` is epoch seconds. If `utc` can't be parsed, the receive time is used.
- **Output files are parsed by downstream tools.** Don't change their file names or line formats. Add new fields or formats as new files or opt-in only.
- **Existing user setups must keep working.** That covers their `config.txt` files, port `15194` and the `/rpr-webhook/...` URL.

## Known issues (remove an entry once it's fixed)
- Only the presence of `ALL_RELEVANT` is checked, so `ALL_RELEVANT=false` still turns it on.
- On some Windows machines, startup fails with `Unable to establish loopback connection`. Since JDK 16, the Windows NIO selector opens an AF_UNIX socket in `%TEMP%`, with no fallback to TCP. Workaround: `-Djdk.net.unixdomain.tmpdir=<short, writable dir>`.
- The queue is not flushed on shutdown, so up to 30 s of messages can be lost.
- `radius` and `location` (RPR) and `guid`, `range` and `language` (Tot!Chat) are received but never written.

## Conventions
- **Testing:** write integration tests only (`@QuarkusTest` + RestAssured), and no unit tests.
  - **Black box:** test through the public interface only. Send input through the HTTP endpoint and config files, and check the result in the log files the app writes. Don't inject beans or call service methods such as `LogWriter`.
  - **Scope:** cover the main flows (happy paths and auth rejection), but no special or edge cases.
  - **Setup:** the `%test` profile writes logs to `build/test-logs` and flushes every 1 s. Wait for output with `TestLogs.awaitLogged`. To prove something was *not* logged, send a valid marker message after it, wait for the marker, then check the files. Each config mode gets its own `QuarkusTestProfile`, pointing `rpr.config-file` at a file in `src/test/resources/config/`.
  - The native exe has no automated tests (deliberately).
- **Releases:** the exe is built by the manual GitHub Actions workflow `.github/workflows/windows-exe.yml` (Actions tab → "Windows exe" → "Run workflow"). It runs the tests and attaches `rpr-logger.exe` to the run. GitHub Releases are created by hand, with tags `vX.Y.Z` and the asset named `rpr-logger.exe`.
