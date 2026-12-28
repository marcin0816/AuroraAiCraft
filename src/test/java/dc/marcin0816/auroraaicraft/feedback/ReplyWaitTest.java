package dc.marcin0816.auroraaicraft.feedback;

import org.junit.jupiter.api.Test;

import static java.util.concurrent.TimeUnit.MINUTES;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

class ReplyWaitTest {
    @Test
    void progressTemporarilyReplacesThinkingUntilTheFinalReply() {
        var reply = new ReplyWait();
        reply.begin(0, false);
        reply.begin(SECONDS.toNanos(12), false);
        assertEquals(18, reply.seconds(SECONDS.toNanos(18)));

        reply.buildStarted();
        assertTrue(reply.pending());
        assertFalse(reply.thinking());
        assertNull(reply.expiration(SECONDS.toNanos(600), true));

        reply.buildFinished(SECONDS.toNanos(610));
        assertTrue(reply.thinking());
        assertEquals(3, reply.seconds(SECONDS.toNanos(613)));
        assertNull(reply.expiration(SECONDS.toNanos(613), true));

        reply.buildStarted();
        assertFalse(reply.thinking());
        reply.buildFinished(SECONDS.toNanos(620));
        assertTrue(reply.thinking());
        assertTrue(reply.afterBuild());
        assertNull(reply.expiration(SECONDS.toNanos(920), true));
        assertEquals("wait.timeout", reply.expiration(SECONDS.toNanos(620) + MINUTES.toNanos(10), true));
        reply.finish();
        assertFalse(reply.thinking());
        assertNull(reply.expiration(SECONDS.toNanos(921), false));
    }

    @Test
    void standaloneAndAlreadyAnsweredBuildsLeaveNoPendingReply() {
        var reply = new ReplyWait();
        reply.buildStarted();
        reply.buildFinished(10);
        assertFalse(reply.pending());

        reply.begin(20, false);
        reply.buildStarted();
        reply.finish();
        reply.buildFinished(30);
        assertFalse(reply.pending());
    }

    @Test
    void interimMessageWhileBuildingWaitsForProgressAndHandlesListenerLoss() {
        var reply = new ReplyWait();
        reply.begin(0, true);
        assertFalse(reply.thinking());
        assertNull(reply.expiration(1, false));
        assertEquals("wait.lost", reply.expiration(SECONDS.toNanos(60) + 1, false));
        reply.finish();
        reply.buildFinished(2);
        assertFalse(reply.thinking());

        reply.begin(3, true);
        reply.buildFinished(4);
        assertTrue(reply.thinking());
    }

    @Test
    void progressAndAiActivityExtendSilenceTimeoutWithoutResettingElapsedDisplay() {
        var reply = new ReplyWait();
        reply.begin(0, false);
        assertNull(reply.expiration(MINUTES.toNanos(9), true));
        // Progress message at 9 minutes keeps the original 9-minute display, but resets silence budget.
        reply.begin(SECONDS.toNanos(540), false);
        reply.pulse(SECONDS.toNanos(550));
        assertNull(reply.expiration(MINUTES.toNanos(15), true));
        assertEquals(MINUTES.toSeconds(15), reply.seconds(MINUTES.toNanos(15)));
        assertEquals("wait.timeout", reply.expiration(MINUTES.toNanos(19) + SECONDS.toNanos(11), true));
    }

    @Test
    void briefListenerFlapsNeverFireWaitLostAndRecoveryClearsGraceClock() {
        var reply = new ReplyWait();
        reply.begin(0, false);
        assertNull(reply.expiration(1, false));
        assertNull(reply.expiration(SECONDS.toNanos(59), false));
        // Listener recovered during grace period, then flapped again: clock restarts from zero.
        assertNull(reply.expiration(SECONDS.toNanos(70), true));
        assertNull(reply.expiration(SECONDS.toNanos(100), false));
        assertEquals("wait.lost", reply.expiration(SECONDS.toNanos(160), false));
    }
}
