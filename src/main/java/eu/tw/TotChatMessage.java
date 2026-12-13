package eu.tw;

/** JSON body Tot!Chat posts to /tot-chat. All values arrive as strings. */
public record TotChatMessage(String guid,
                             String sender,
                             String channel,
                             String content,
                             String charname,
                             String range,
                             String language,
                             String utc) {
}
