package eu.tw;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;
import java.util.Date;

@Path("/rpr-webhook/{server}/{secret}")
public class RprResource {

    private final LogWriter logWriter;
    private final Config config;

    public RprResource(LogWriter logWriter, Config config) {
        this.logWriter = logWriter;
        this.config = config;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public String receiveMessage(@Context UriInfo uriInfo,
                                 @PathParam("server") String server,
                                 @PathParam("secret") String secret) {
        if (!config.secretMatches(secret)) {
            System.out.println("Mismatching secret provided!");
            return "";
        }
        String message = uriInfo.getQueryParameters().getFirst("message");
        String sender = uriInfo.getQueryParameters().getFirst("sender");
        String character = uriInfo.getQueryParameters().getFirst("character");
        String radius = uriInfo.getQueryParameters().getFirst("radius");
        String location = uriInfo.getQueryParameters().getFirst("location");
        String channel = uriInfo.getQueryParameters().getFirst("channel");
        if (config.isRelevant(character)) {
            logWriter.enQueue(new LogEntry(message, sender, character, radius, location, channel, new Date(), server));
        } else {
            System.out.println("Skipping irrelevant message from " + character);
        }
        return "{}";
    }
}