package dc.marcin0816.auroraaicraft.feedback;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class MailboxHeartbeatTest {
    @Test
    void briefSubscriptionGapsKeepListenerAliveUntilGraceExpires(@TempDir Path dir) throws Exception {
        Plugin plugin = (Plugin) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Plugin.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDataFolder" -> dir.toFile();
                    case "isEnabled" -> false;
                    case "getLogger" -> Logger.getLogger("MailboxHeartbeatTest");
                    case "toString" -> "stub";
                    default -> null;
                });
        try (Mailbox mailbox = new Mailbox(plugin, new Messages("en"), BuildArea.LEGACY, request -> Map.of())) {
            String boot = mailbox.boot();
            pulse(dir, "bridge.json", boot, false, System.currentTimeMillis());
            pulse(dir, "listener.json", boot, true, System.currentTimeMillis());
            mailbox.heartbeat();
            assertTrue(mailbox.listening());

            // Event stream unsubscribes briefly while the bridge process keeps pulsing.
            pulse(dir, "listener.json", boot, false, System.currentTimeMillis());
            mailbox.heartbeat();
            assertTrue(mailbox.listening());
            assertTrue(mailbox.signal().connected());

            Field graceField = Mailbox.class.getDeclaredField("lastListenerPulse");
            graceField.setAccessible(true);
            graceField.setLong(mailbox, System.currentTimeMillis() - 26_000);
            pulse(dir, "bridge.json", boot, false, System.currentTimeMillis());
            mailbox.heartbeat();
            assertFalse(mailbox.listening());
            assertTrue(mailbox.signal().connected());

            // A new subscribed listener heartbeat restores listening immediately.
            pulse(dir, "listener.json", boot, true, System.currentTimeMillis());
            mailbox.heartbeat();
            assertTrue(mailbox.listening());

            // Dead bridge: both heartbeats stop and expire.
            long stale = System.currentTimeMillis() - 30_000;
            pulse(dir, "bridge.json", boot, false, stale);
            pulse(dir, "listener.json", boot, true, stale);
            graceField.setLong(mailbox, System.currentTimeMillis() - 26_000);
            mailbox.heartbeat();
            assertFalse(mailbox.listening());
            assertFalse(new Mailbox.Signal("ssh", "1.3.2", System.currentTimeMillis() - 26_000, false).connected());
        }
    }

    private static void pulse(Path dir, String name, String boot, boolean subscribed, long time) throws Exception {
        Mailbox.write(dir.resolve(name), "{\"boot\":\"" + boot + "\",\"time\":" + time
                + ",\"version\":\"1.3.2\",\"profile\":\"ssh\",\"subscribed\":" + subscribed + "}");
    }
}
