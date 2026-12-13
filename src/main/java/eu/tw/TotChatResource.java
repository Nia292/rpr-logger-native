package eu.tw;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Date;

/** Tot!Chat webhook: JSON body, server name and secret in headers. Writes to the same log files as RPR. */
@Path("/tot-chat")
public class TotChatResource {

    private final LogWriter logWriter;
    private final Config config;

    public TotChatResource(LogWriter logWriter, Config config) {
        this.logWriter = logWriter;
        this.config = config;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response receiveMessage(@HeaderParam("X-TW-Server") String server,
                                   @HeaderParam("X-TW-Secretkey") String secret,
                                   TotChatMessage msg) {
        if (!config.secretMatches(secret)) {
            System.out.println("Mismatching secret provided!");
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        if (config.isRelevant(msg.charname())) {
            logWriter.enQueue(new LogEntry(msg.content(), msg.sender(), msg.charname(), msg.range(), null,
                    msg.channel(), timestamp(msg.utc()), server));
        } else {
            System.out.println("Skipping irrelevant message from " + msg.charname());
        }
        return Response.ok("{}").build();
    }

    /** utc is expected as epoch seconds; falls back to the receive time. */
    private static Date timestamp(String utc) {
        if (utc == null || utc.isBlank()) {
            return new Date();
        }
        try {
            return new Date(Long.parseLong(utc.trim()) * 1000);
        } catch (NumberFormatException e) {
            return new Date();
        }
    }
}
