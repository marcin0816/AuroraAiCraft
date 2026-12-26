package dc.marcin0816.auroraaicraft.feedback;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import java.util.concurrent.TimeUnit;

/** A single chat reply can span several builds. Only the gaps between them are timed. */
public final class ReplyWait {
    private enum Phase { IDLE, THINKING, BUILDING, FOLLOW_UP }

    private Phase phase = Phase.IDLE;
    private long startNanos;

    public void begin(long now, boolean running) {
        if (pending()) return; // An interim message doesn't restart the counter.
        phase = running ? Phase.BUILDING : Phase.THINKING;
        startNanos = now;
    }

    public void buildStarted() {
        if (pending()) phase = Phase.BUILDING;
    }

    public void buildFinished(long now) {
        if (phase != Phase.BUILDING) return;
        phase = Phase.FOLLOW_UP;
        startNanos = now;
    }

    public void finish() {
        phase = Phase.IDLE;
    }

    public boolean pending() {
        return phase != Phase.IDLE;
    }

    public boolean thinking() {
        return phase == Phase.THINKING || phase == Phase.FOLLOW_UP;
    }

    public boolean afterBuild() {
        return phase == Phase.FOLLOW_UP;
    }

    public long seconds(long now) {
        return TimeUnit.NANOSECONDS.toSeconds(now - startNanos);
    }

    public String expiration(long now, boolean listening) {
        if (!pending()) return null;
        if (!listening) return "wait.lost";
        return thinking() && seconds(now) >= 300 ? "wait.timeout" : null;
    }

    public String display(long now, Messages messages) {
        int frame = (int) (TimeUnit.NANOSECONDS.toMillis(now - startNanos) / 400 % 3);
        return "✦ " + messages.text("wait.thinking", ".".repeat(frame + 1), seconds(now));
    }
}
