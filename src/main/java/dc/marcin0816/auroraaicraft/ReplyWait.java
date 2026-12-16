package dc.marcin0816.auroraaicraft;

import java.util.concurrent.TimeUnit;

/** Time since a delivered chat request, independent of server ticks and wall clock changes. */
record ReplyWait(long startNanos) {
    long seconds(long now) {
        return TimeUnit.NANOSECONDS.toSeconds(now - startNanos);
    }

    String expiration(long now, boolean listening) {
        if (!listening) return "wait.lost";
        return seconds(now) >= 300 ? "wait.timeout" : null;
    }

    String display(long now, Messages messages) {
        int frame = (int) (TimeUnit.NANOSECONDS.toMillis(now - startNanos) / 400 % 3);
        return "✦ " + messages.text("wait.thinking", ".".repeat(frame + 1), seconds(now));
    }
}
