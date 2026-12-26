package dc.marcin0816.auroraaicraft.feedback;

import org.junit.jupiter.api.Test;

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
        assertEquals("wait.timeout", reply.expiration(SECONDS.toNanos(920), true));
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
        assertEquals("wait.lost", reply.expiration(1, false));
        reply.finish();
        reply.buildFinished(2);
        assertFalse(reply.thinking());

        reply.begin(3, true);
        reply.buildFinished(4);
        assertTrue(reply.thinking());
    }
}
