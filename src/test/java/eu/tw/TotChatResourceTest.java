package eu.tw;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static eu.tw.TestLogs.awaitLogged;
import static eu.tw.TestLogs.jsonLines;
import static eu.tw.TestLogs.sendTot;
import static eu.tw.TestLogs.textLines;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tot!Chat webhook in local mode: messages land in the same files and format as RPR messages.
 */
@QuarkusTest
class TotChatResourceTest {

    @BeforeEach
    void cleanLogDir() {
        TestLogs.clean();
    }

    @Test
    void writesMessageToTextAndJsonLogs() {
        sendTot("local", "local-instance", "c", "hello tot", "1700000000")
                .statusCode(200).body(is("{}"));
        awaitLogged("[c] hello tot");

        List<String> text = textLines();
        assertEquals(1, text.size());
        assertTrue(text.get(0).matches(
                "\\[local]\\[1700000000000]\\[\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}[^]]+]\\[Local]\\[s]\\[c] hello tot"),
                text.get(0));

        List<String> json = jsonLines();
        assertEquals(1, json.size());
        assertEquals(
                "{\"time\":1700000000000,\"channel\":\"Local\",\"sender\":\"s\",\"character\":\"c\",\"message\":\"hello tot\",\"server\":\"local\"}",
                json.get(0));
    }

    @Test
    void rejectsWrongSecret() {
        sendTot("local", ".*", "c", "rejected", "1700000000").statusCode(401);
        sendTot("local", "local-instance", "c", "marker", "1700000000").statusCode(200);
        awaitLogged("[c] marker");

        assertEquals(1, textLines().size(), textLines().toString());
    }
}
