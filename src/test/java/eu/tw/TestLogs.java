package eu.tw;

import io.restassured.response.ValidatableResponse;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;

/**
 * Black-box helpers: call the webhook over HTTP and read the log files the app writes
 * to build/test-logs (see %test profile; the scheduler flushes every second).
 */
final class TestLogs {

    static final Path LOG_DIR = Path.of("build", "test-logs");

    private TestLogs() {
    }

    static void clean() {
        if (!Files.exists(LOG_DIR)) {
            return;
        }
        try (Stream<Path> files = Files.walk(LOG_DIR)) {
            files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ValidatableResponse send(String server, String secret, String character, String message) {
        return given()
                .queryParam("message", message)
                .queryParam("sender", "s")
                .queryParam("character", character)
                .queryParam("channel", "Local")
                .when().get("/rpr-webhook/{server}/{secret}", server, secret)
                .then().statusCode(200);
    }

    /**
     * POSTs a Tot!Chat message the way the mod does: its body template as text/plain.
     * The status is left to the caller.
     */
    static ValidatableResponse sendTot(String server, String secret, String charname, String content, String utc) {
        String body = """
                {
                    "guid":"F42B257340C3C49C9365A1A8D5DEB33A",
                    "sender":"s",
                    "channel":"Local",
                    "content":"%s",
                    "charname":"%s",
                    "range":"Say",
                    "language":"",
                    "utc":"%s"
                }""".formatted(content, charname, utc);
        return given()
                .header("X-TW-Server", server)
                .header("X-TW-Secretkey", secret)
                .contentType("text/plain; charset=utf-8")
                .body(body)
                .when().post("/tot-chat")
                .then();
    }

    /**
     * Waits until a text line ending with {@code suffix} is written, and the JSON file has caught up.
     * Everything sent before that message is written in the same or an earlier flush,
     * so afterwards the files can be checked for what was (not) logged.
     */
    static void awaitLogged(String suffix) {
        await().atMost(Duration.ofSeconds(10)).until(() ->
                textLines().stream().anyMatch(l -> l.endsWith(suffix))
                        && jsonLines().size() == textLines().size());
    }

    static List<String> textLines() {
        return readLines(todaysLog("log"));
    }

    static List<String> jsonLines() {
        return readLines(todaysLog("json"));
    }

    /** Mirrors the file-name contract: YYYY_M_D_rpr_chat.{log,json}, no zero padding. */
    private static Path todaysLog(String extension) {
        LocalDate d = LocalDate.now();
        return LOG_DIR.resolve(d.getYear() + "_" + d.getMonthValue() + "_" + d.getDayOfMonth() + "_rpr_chat." + extension);
    }

    private static List<String> readLines(Path file) {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
