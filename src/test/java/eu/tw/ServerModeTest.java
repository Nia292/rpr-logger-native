package eu.tw;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static eu.tw.TestLogs.awaitLogged;
import static eu.tw.TestLogs.send;
import static eu.tw.TestLogs.textLines;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Server mode: config file with SECRET and ALL_RELEVANT, as server operators set it up. */
@QuarkusTest
@TestProfile(ServerModeTest.Profile.class)
class ServerModeTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("rpr.config-file", "src/test/resources/config/server.txt");
        }
    }

    @BeforeEach
    void cleanLogDir() {
        TestLogs.clean();
    }

    @Test
    void logsMessageSentWithConfiguredSecret() {
        send("TWEL", "test-secret", "Conan", "by Crom").body(is("{}"));
        awaitLogged("[Conan] by Crom");

        List<String> text = textLines();
        assertEquals(1, text.size());
        assertTrue(text.get(0).startsWith("[TWEL]"), text.get(0));
    }
}
