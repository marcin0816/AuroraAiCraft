package dc.marcin0816.auroraaicraft.feedback;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FeedbackClaimsTest {
    private final FeedbackClaims claims = new FeedbackClaims();
    private static final long NOW = 1798236450961L;
    private static final String ID = String.valueOf(NOW);

    @Test
    void onlyAnIndependentCompetingWatchShouldRetire() {
        claims.build(NOW, 4);
        assertEquals(Map.of("accepted", true, "duplicateListener", false), claims.claim(ID, "A", 4, NOW));
        assertEquals(Map.of("accepted", false, "duplicateListener", false), claims.claim(ID, "A", 4, NOW));
        assertEquals(Map.of("accepted", false, "duplicateListener", true), claims.claim(ID, "B", 4, NOW));
        claims.build(NOW + 1, 5);
        assertEquals(true, claims.claim(String.valueOf(NOW + 1), "B", 5, NOW + 2).get("accepted"));
    }

    @Test
    void anotherRevisionOrRestartCannotClaimOldEventsEvenWithANewGuard() {
        assertThrows(Messages.Problem.class, () -> claims.claim(ID, "A", 1, NOW));
        claims.build(NOW, 1);
        assertThrows(Messages.Problem.class, () -> claims.claim(ID, "A", 2, NOW));
        assertThrows(Messages.Problem.class, () -> claims.claim(ID, "", 1, NOW));
        assertThrows(Messages.Problem.class, () -> claims.claim(ID, "A", 1, NOW + 120001));
        claims.build(NOW + 10, 2);
        assertThrows(Messages.Problem.class, () -> claims.claim(ID, "A", 1, NOW + 11));
    }

    @Test
    void probesAndFeedbackAreIndependentAndHaveDifferentLifetimes() {
        claims.build(NOW, 3);
        claims.doctor(NOW + 1, 3);
        var probe = String.valueOf(NOW + 1);
        assertEquals(true, claims.claim(probe, "A", 3, NOW + 2).get("accepted"));
        assertEquals(true, claims.claim(probe, "B", 3, NOW + 3).get("duplicateListener"));
        assertThrows(Messages.Problem.class, () -> claims.claim(probe, "B", 3, NOW + 60002));
        assertEquals(true, claims.claim(ID, "A", 3, NOW + 60002).get("accepted"));
    }
}
