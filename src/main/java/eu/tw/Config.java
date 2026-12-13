package eu.tw;

import io.quarkus.runtime.StartupEvent;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@ApplicationScoped
public class Config {
    private final Set<String> relevantCharacters;
    private final boolean allRelevant;
    private final String secret;

    public Config(@ConfigProperty(name = "rpr.config-file", defaultValue = "./config.txt") String configFile) {
        Path configPath = Paths.get(configFile);
        if (Files.exists(configPath)) {
            try {
                String configFileValue = Files.readString(configPath, StandardCharsets.UTF_8);
                this.relevantCharacters = getConfigValue(configFileValue, "RELEVANT_CHARACTERS")
                        .map(Config::getRelevantCharacters)
                        .orElse(Set.of());
                this.allRelevant = getConfigValue(configFileValue,"ALL_RELEVANT").isPresent();
                // An empty SECRET would let requests without a secret through
                this.secret = getConfigValue(configFileValue, "SECRET")
                        .filter(s -> !s.isEmpty())
                        .orElse("changeme");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        } else {
            this.relevantCharacters = Set.of();
            this.allRelevant = true;
            this.secret = "local-instance";
        }
    }

    static Set<String> getRelevantCharacters(String line) {
        return Stream.of(line.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    public boolean isRelevant(String character) {
        if (allRelevant) {
            return true;
        }
        return relevantCharacters.contains(character.trim().toLowerCase());
    }

    public boolean secretMatches(String secret) {
        if (secret == null) {
            return false;
        }
        // Exact, constant-time comparison. Never treat the incoming value as a pattern.
        return MessageDigest.isEqual(
                this.secret.getBytes(StandardCharsets.UTF_8),
                secret.getBytes(StandardCharsets.UTF_8));
    }

    private Optional<String> getConfigValue(String configFileContent, String configKey) {
        return Stream.of(configFileContent.split("\n"))
                .map(String::trim)
                .filter(line -> line.startsWith(configKey))
                .findFirst()
                .map(Config::valueOf);
    }

    /** "KEY=value" gives "value"; a bare "KEY" or "KEY=" gives "" instead of failing. */
    private static String valueOf(String line) {
        String[] parts = line.split("=");
        return parts.length > 1 ? parts[1].trim() : "";
    }

    void startup(@Observes StartupEvent event) {
        System.out.println("####################");
        System.out.println("#### RPR Logger ####");
        System.out.println("####################");
        System.out.println("- Secret: " + this.secret);
        if (this.secret.equals("local-instance")) {
            System.out.println("- Webhook URL: http://localhost:15194/rpr-webhook/local/local-instance");
        } else {
            System.out.println("- Webhook URL: http://localhost:15194/rpr-webhook/<server>/" + this.secret);
        }
        System.out.println("- Tot!Chat URL: http://localhost:15194/tot-chat (headers X-TW-Server, X-TW-Secretkey: " + this.secret + ")");
    }
}
