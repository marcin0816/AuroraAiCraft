package dc.marcin0816.auroraaicraft.feedback;

import java.util.Map;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Only Paper's main thread issues and claims events, even across independent SSH bridges. */
public final class FeedbackClaims {
    private static final class Ticket {
        final String id;
        final long revision;
        final long expires;
        String listener;

        Ticket(long id, long revision, long lifetime) {
            this.id = Long.toString(id);
            this.revision = revision;
            expires = id + lifetime;
        }
    }

    private Ticket build, doctor;

    public void build(long id, long revision) { build = new Ticket(id, revision, 120_000); }
    public void doctor(long id, long revision) { doctor = new Ticket(id, revision, 60_000); }

    public Map<String, Object> claim(String event, String listener, long revision, long now) {
        require(listener.matches("[a-zA-Z0-9_-]{1,80}"), "error.request", "listener");
        var ticket = build != null && build.id.equals(event) ? build : doctor;
        require(ticket != null && ticket.id.equals(event) && ticket.revision == revision && now <= ticket.expires,
                "error.expired");
        if (ticket.listener != null) {
            return Map.of("accepted", false, "duplicateListener", !listener.equals(ticket.listener));
        }
        ticket.listener = listener;
        return Map.of("accepted", true, "duplicateListener", false);
    }
}
