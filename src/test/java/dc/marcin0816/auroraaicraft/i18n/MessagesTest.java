package dc.marcin0816.auroraaicraft.i18n;

import dc.marcin0816.auroraaicraft.feedback.ReplyWait;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.Plan;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MessagesTest {
    private Properties catalog(String lang) throws IOException {
        var properties = new Properties();
        try (var in = getClass().getResourceAsStream("/lang/" + lang + ".properties")) {
            assertNotNull(in);
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    @Test
    void catalogsHaveMatchingKeysAndArguments() throws IOException {
        var pl = catalog("pl");
        var en = catalog("en");
        assertEquals(pl.stringPropertyNames(), en.stringPropertyNames());
        for (String key : en.stringPropertyNames()) {
            assertEquals(pl.getProperty(key).split("%s", -1).length,
                    en.getProperty(key).split("%s", -1).length, key);
        }
    }

    @Test
    void automaticLanguageTracksTheClientAndExplicitLanguageWins() {
        var m = new Messages("auto");
        var polish = Locale.forLanguageTag("pl-PL");
        m.updateLocale(polish);
        assertEquals("Gotowe do pracy", m.text("status.ready"));
        m.updateLocale(Locale.JAPAN);
        assertEquals("Ready to build", m.text("status.ready"));
        m.select("en", polish);
        m.updateLocale(polish);
        assertEquals("Ready to build", m.text("status.ready"));
        m.select("pl", Locale.US);
        assertTrue(m.text("chat.shortcuts").contains("wznów"));
    }

    @Test
    void demoStagesSwitchWithoutReparsingOrAlteringCustomLabels() throws IOException {
        var m = new Messages("pl");
        try (var in = getClass().getResourceAsStream("/plans/aurora.json")) {
            assertNotNull(in);
            var demo = Plan.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(),
                    BuildArea.LEGACY);
            var first = demo.sections().getFirst();
            assertTrue(first.title(m).contains("taras"));
            m.select("en", Locale.US);
            assertTrue(first.title(m).contains("terrace"));
            assertTrue(demo.sections().stream().allMatch(stage -> !stage.title(m).equals(stage.label())));
        }
        var custom = Plan.parse(JsonParser.parseString("""
            {"label":"Zamek","cells":[[1,2,3,"stone"]]}
            """).getAsJsonObject(), BuildArea.LEGACY);
        assertEquals("Zamek", custom.sections().getFirst().title(m));
    }

    @Test
    void validationErrorsCanBeLocalizedAfterParsing() {
        var error = assertThrows(Messages.Problem.class, () -> BuildArea.LEGACY.check(0, -9, 0));
        assertTrue(new Messages("en").error(error).startsWith("Outside"));
        assertTrue(new Messages("pl").error(error).startsWith("Poza"));
    }

    @Test
    void pendingReplyAnimatesAndExpiresOnTimeoutOrLostListener() {
        long start = 123456L;
        var pending = new ReplyWait();
        pending.begin(start, false);
        var pl = new Messages("pl");
        assertTrue(pending.display(start, pl).contains("AI myśli."));
        assertNotEquals(pending.display(start, pl), pending.display(start + 450_000_000L, pl));
        assertTrue(pending.display(start + TimeUnit.SECONDS.toNanos(18), new Messages("en")).contains("18 s"));
        assertNull(pending.expiration(start + TimeUnit.SECONDS.toNanos(299), true));
        assertNull(pending.expiration(start, false));
        assertEquals("wait.lost", pending.expiration(start + TimeUnit.SECONDS.toNanos(60), false));
        assertEquals("wait.timeout", pending.expiration(start + TimeUnit.MINUTES.toNanos(10), true));
    }
}
