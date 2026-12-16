package dc.marcin0816.auroraaicraft;

import java.util.concurrent.TimeUnit;

/** A single chat reply can span several builds. Only the gaps between them are timed. */
final class ReplyWait {
    private enum Phase { IDLE, THINKING, BUILDING, FOLLOW_UP }

    private Phase phase = Phase.IDLE;
    private long startNanos;

    void begin(long now, boolean running) {
        if (pending()) return; // An interim message doesn't restart the counter.
        phase = running ? Phase.BUILDING : Phase.THINKING;
        startNanos = now;
    }

    void buildStarted() {
        if (pending()) phase = Phase.BUILDING;
    }

    void buildFinished(long now) {
        if (phase != Phase.BUILDING) return;
        phase = Phase.FOLLOW_UP;
        startNanos = now;
    }

    void finish() {
        phase = Phase.IDLE;
    }

    boolean pending() {
        return phase != Phase.IDLE;
    }

    boolean thinking() {
        return phase == Phase.THINKING || phase == Phase.FOLLOW_UP;
    }

    boolean afterBuild() {
        return phase == Phase.FOLLOW_UP;
    }

    long seconds(long now) {
        return TimeUnit.NANOSECONDS.toSeconds(now - startNanos);
    }

    String expiration(long now, boolean listening) {
        if (!pending()) return null;
        if (!listening) return "wait.lost";
        return thinking() && seconds(now) >= 300 ? "wait.timeout" : null;
    }

    String display(long now, Messages messages) {
        int frame = (int) (TimeUnit.NANOSECONDS.toMillis(now - startNanos) / 400 % 3);
        return "✦ " + messages.text("wait.thinking", ".".repeat(frame + 1), seconds(now));
    }
}
