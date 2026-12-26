package dc.marcin0816.auroraaicraft.feedback;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileInputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

@EnabledOnOs(OS.WINDOWS)
@Timeout(5)
class MailboxTest {
    private static final String OLD = "{\"revision\":1}";
    private static final String NEW = "{\"revision\":2}";

    @Test
    void aBriefReaderLockDoesNotLoseTheNewRevision(@TempDir Path dir) throws Exception {
        Path target = Files.writeString(dir.resolve("state.json"), OLD);
        try (var io = Executors.newSingleThreadExecutor()) {
            Future<?> write;
            try (var reader = new FileInputStream(target.toFile())) {
                write = io.submit(() -> {
                    Mailbox.write(target, NEW);
                    return null;
                });
                assertThrows(TimeoutException.class, () -> write.get(50, TimeUnit.MILLISECONDS));
                assertEquals(OLD, Files.readString(target));
            }
            write.get(2, TimeUnit.SECONDS);
        }
        assertEquals(NEW, Files.readString(target));
    }

    @Test
    void aPersistentLockIsReportedAndLeavesOnlyTheLastGoodSnapshot(@TempDir Path dir) throws Exception {
        Path target = Files.writeString(dir.resolve("state.json"), OLD);
        try (var reader = new FileInputStream(target.toFile())) {
            assertThrows(AccessDeniedException.class, () -> Mailbox.write(target, NEW));
        }
        assertEquals(OLD, Files.readString(target));
        try (var files = Files.list(dir)) {
            assertEquals(List.of(target), files.toList());
        }
    }
}
