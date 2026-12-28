package dc.marcin0816.auroraaicraft.feedback;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import java.util.concurrent.TimeUnit;

/** Tracks a chat reply. Only sustained silence or a sustained lost listener ends the wait. */
public final class ReplyWait {
    static final long SILENCE_LIMIT_NANOS = TimeUnit.MINUTES.toNanos(10);
    static final long LOST_GRACE_NANOS = TimeUnit.SECONDS.toNanos(60);

    private enum Phase { IDLE, THINKING, BUILDING, FOLLOW_UP }

    private Phase phase = Phase.IDLE;
    private long startNanos;
    private long activityNanos;
    private long lostSinceNanos = -1;

    public void begin(long now, boolean running) {
        if (!pending()) {
            phase = running ? Phase.BUILDING : Phase.THINKING;
            startNanos = now;
        }
        pulse(now);
    }

    /** Any confirmed AI activity keeps the wait alive without resetting the displayed elapsed time. */
    public void pulse(long now) {
        if (!pending()) return;
        activityNanos = now;
        lostSinceNanos = -1;
        if (phase == Phase.FOLLOW_UP) phase = Phase.THINKING;
    }

    public void buildStarted() {
        if (pending()) phase = Phase.BUILDING;
    }

    public void buildFinished(long now) {
        if (phase != Phase.BUILDING) return;
        phase = Phase.FOLLOW_UP;
        startNanos = now;
        activityNanos = now;
        lostSinceNanos = -1;
    }

    public void finish() {
        phase = Phase.IDLE;
        lostSinceNanos = -1;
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
        if (listening) {
            lostSinceNanos = -1;
            return now - activityNanos >= SILENCE_LIMIT_NANOS ? "wait.timeout" : null;
        }
        if (lostSinceNanos < 0) lostSinceNanos = now;
        if (now - lostSinceNanos >= LOST_GRACE_NANOS) return "wait.lost";
        return now - activityNanos >= SILENCE_LIMIT_NANOS ? "wait.timeout" : null;
    }

    public String display(long now, Messages messages) {
        int frame = (int) (TimeUnit.NANOSECONDS.toMillis(now - startNanos) / 400 % 3);
        return "✦ " + messages.text("wait.thinking", ".".repeat(frame + 1), seconds(now));
    }
}
