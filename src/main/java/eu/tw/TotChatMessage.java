package eu.tw;

import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * JSON body Tot!Chat posts to /tot-chat. All values arrive as strings.
 * Registered for reflection because TotChatResource parses it by hand, which the native build can't see.
 */
@RegisterForReflection
public record TotChatMessage(String guid,
                             String sender,
                             String channel,
                             String content,
                             String charname,
                             String range,
                             String language,
                             String utc) {
}
