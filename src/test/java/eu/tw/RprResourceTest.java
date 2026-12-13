package eu.tw;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static eu.tw.TestLogs.awaitLogged;
import static eu.tw.TestLogs.jsonLines;
import static eu.tw.TestLogs.send;
import static eu.tw.TestLogs.textLines;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Local mode: no config file, so the secret is "local-instance" and every character is logged.
 */
@QuarkusTest
class RprResourceTest {

    @BeforeEach
    void cleanLogDir() {
        TestLogs.clean();
    }

    @Test
    void writesMessageToTextAndJsonLogs() {
        send("local", "local-instance", "c", "hello world").body(is("{}"));
        awaitLogged("[c] hello world");

        List<String> text = textLines();
        assertEquals(1, text.size());
        assertTrue(text.get(0).matches(
                "\\[local]\\[\\d+]\\[\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}[^]]+]\\[Local]\\[s]\\[c] hello world"),
                text.get(0));

        List<String> json = jsonLines();
        assertEquals(1, json.size());
        assertTrue(json.get(0).matches(
                "\\{\"time\":\\d+,\"channel\":\"Local\",\"sender\":\"s\",\"character\":\"c\",\"message\":\"hello world\",\"server\":\"local\"}"),
                json.get(0));
    }

    @Test
    void rejectsWrongSecret() {
        // ".*" also guards against the secret ever being matched as a regex again
        send("local", ".*", "c", "rejected").body(emptyString());
        send("local", "local-instance", "c", "marker");
        awaitLogged("[c] marker");

        assertEquals(1, textLines().size(), textLines().toString());
    }
}
