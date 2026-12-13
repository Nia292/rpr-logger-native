package eu.tw;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.inject.Inject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs in local mode: assumes no config.txt in the working directory, so the secret is "local-instance".
 * Logs go to build/test-logs (see %test profile); the scheduler is off, so tests flush explicitly.
 */
@QuarkusTest
class RprResourceTest {

    private static final Path LOG_DIR = Path.of("build", "test-logs");

    @Inject
    LogWriter logWriter;

    @BeforeEach
    void cleanLogDir() throws IOException {
        logWriter.writeToFile(); // drain anything a previous (failed) test left queued
        if (Files.exists(LOG_DIR)) {
            try (Stream<Path> files = Files.walk(LOG_DIR)) {
                files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
    }

    @Test
    void writesMessageToTextAndJsonLogs() throws IOException {
        send("local-instance").body(is("{}"));
        logWriter.writeToFile();

        List<String> text = Files.readAllLines(todaysLog("log"), StandardCharsets.UTF_8);
        assertEquals(1, text.size());
        assertTrue(text.get(0).matches(
                "\\[local]\\[\\d+]\\[\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}[^]]+]\\[Local]\\[s]\\[c] hello world"),
                text.get(0));

        List<String> json = Files.readAllLines(todaysLog("json"), StandardCharsets.UTF_8);
        assertEquals(1, json.size());
        assertTrue(json.get(0).matches(
                "\\{\"time\":\\d+,\"channel\":\"Local\",\"sender\":\"s\",\"character\":\"c\",\"message\":\"hello world\",\"server\":\"local\"}"),
                json.get(0));
    }

    @Test
    void rejectsWrongSecretAndWritesNothing() {
        // ".*" also guards against the secret ever being matched as a regex again
        send(".*").body(emptyString());
        logWriter.writeToFile();

        assertFalse(Files.exists(todaysLog("log")));
        assertFalse(Files.exists(todaysLog("json")));
    }

    private static io.restassured.response.ValidatableResponse send(String secret) {
        return given()
                .queryParam("message", "hello world")
                .queryParam("sender", "s")
                .queryParam("character", "c")
                .queryParam("channel", "Local")
                .when().get("/rpr-webhook/{server}/{secret}", "local", secret)
                .then().statusCode(200);
    }

    /** Mirrors the file-name contract: YYYY_M_D_rpr_chat.{log,json}, no zero padding. */
    private static Path todaysLog(String extension) {
        LocalDate d = LocalDate.now();
        return LOG_DIR.resolve(d.getYear() + "_" + d.getMonthValue() + "_" + d.getDayOfMonth() + "_rpr_chat." + extension);
    }
}
