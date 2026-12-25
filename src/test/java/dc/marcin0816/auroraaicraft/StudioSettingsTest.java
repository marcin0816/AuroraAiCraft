package dc.marcin0816.auroraaicraft;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class StudioSettingsTest {
    @Test
    void defaultsFollowOwnerWithoutChangingTheLegacyCoordinateSystem() {
        var defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/config.yml")), StandardCharsets.UTF_8));
        var fresh = WorldSettings.read(defaults);
        assertTrue(fresh.auto());
        assertTrue(fresh.accepts("other"));
        assertEquals(List.of(0, 63, 0), fresh.origin("other").coordinates());
        assertFalse(defaults.getBoolean("forward-chat"));
        var old = new YamlConfiguration();
        old.setDefaults(defaults);
        old.set("world", "studio");
        old.set("floor-y", 67);
        old.set("center-x", 42);
        var fixed = WorldSettings.read(old);
        assertFalse(fixed.auto());
        assertTrue(fixed.accepts("studio"));
        assertFalse(fixed.accepts("other"));
        assertEquals(List.of(42, 67, 0), fixed.origin("studio").coordinates());
    }

    @Test
    void badAllowListCannotSilentlyAllowEverything() throws Exception {
        var config = new YamlConfiguration();
        config.loadFromString("""
            world: auto
            allowed-worlds: [island, cave]
            world-origins:
              cave: [1, 25, -3]
            """);
        var settings = WorldSettings.read(config);
        assertTrue(settings.accepts("island"));
        assertFalse(settings.accepts("other"));
        assertEquals(List.of(1,25,-3), settings.origin("cave").coordinates());
        assertEquals(List.of(0,63,0), settings.origin("island").coordinates());
        config.set("world-origins.cave", List.of(1, 2.5, 3));
        assertThrows(Messages.Problem.class, () -> WorldSettings.read(config));
        config.set("world-origins", null);
        config.set("allowed-worlds", "island");
        assertThrows(Messages.Problem.class, () -> WorldSettings.read(config));
        config.set("allowed-worlds", List.of(12));
        assertThrows(Messages.Problem.class, () -> WorldSettings.read(config));
    }

    @Test
    void requestCannotCrossBootWorldOriginPlayerOrRevision() {
        var target = new BuildTarget("server", "boot", 9, "Tester", "owner", "world", List.of(0,63,0));
        Map<String, Object> state = new LinkedHashMap<>();
        target.describe(state);
        JsonObject source = new Gson().toJsonTree(state).getAsJsonObject();
        assertEquals(target, BuildTarget.parse(source));
        for (String field : List.of("player", "playerUuid", "worldUuid", "boot", "serverId", "revision", "origin")) {
            JsonObject stale = source.deepCopy();
            if (field.equals("origin")) stale.add(field, new Gson().toJsonTree(List.of(0,62,0)));
            else if (field.equals("revision")) stale.addProperty(field, 8);
            else stale.addProperty(field, "different");
            assertNotEquals(target, BuildTarget.parse(stale), field);
        }
        assertThrows(Messages.Problem.class, () -> BuildTarget.parse(null));
        assertThrows(Messages.Problem.class, () -> BuildTarget.parse(new JsonObject()));
    }
}
