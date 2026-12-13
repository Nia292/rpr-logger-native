package eu.tw;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static eu.tw.TestLogs.awaitLogged;
import static eu.tw.TestLogs.send;
import static eu.tw.TestLogs.textLines;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Config file with RELEVANT_CHARACTERS: only listed characters are logged. */
@QuarkusTest
@TestProfile(CharacterFilterTest.Profile.class)
class CharacterFilterTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("rpr.config-file", "src/test/resources/config/filter.txt");
        }
    }

    @BeforeEach
    void cleanLogDir() {
        TestLogs.clean();
    }

    @Test
    void logsListedCharacterAndSkipsOthers() {
        send("TWEL", "test-secret", "Eve", "not listed");
        send("TWEL", "test-secret", "Bob", "listed");
        awaitLogged("[Bob] listed");

        assertEquals(1, textLines().size(), textLines().toString());
    }
}
