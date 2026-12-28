package dc.marcin0816.auroraaicraft.config;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.BuildTarget;
import dc.marcin0816.auroraaicraft.model.Plan;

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
        assertTrue(WorldSettings.enabled(defaults));
        assertEquals(new BuildArea(200, 200), fresh.limit());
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
        assertEquals(BuildArea.LEGACY, fixed.limit());
        assertFalse(fixed.auto());
        assertTrue(fixed.accepts("studio"));
        assertFalse(fixed.accepts("other"));
        assertEquals(List.of(42, 67, 0), fixed.origin("studio").coordinates());
    }

    @Test
    void networkOfflineModeRequiresExplicitAuthMeEvenForLegacyConfigs() throws Exception {
        var config = new YamlConfiguration();
        assertFalse(WorldSettings.requireAuthMe(config, true, ""));
        assertFalse(WorldSettings.requireAuthMe(config, false, "127.0.0.1"));
        for (String bind : List.of("", "0.0.0.0", "192.168.0.5")) {
            assertThrows(Messages.Problem.class, () -> WorldSettings.requireAuthMe(config, false, bind));
        }
        config.loadFromString("require-authme: true");
        assertTrue(WorldSettings.requireAuthMe(config, false, ""));
        assertTrue(WorldSettings.requireAuthMe(config, false, "127.0.0.1"));
        assertTrue(WorldSettings.requireAuthMe(config, true, ""));
        config.loadFromString("require-authme: false");
        assertThrows(Messages.Problem.class, () -> WorldSettings.requireAuthMe(config, false, ""));
        config.loadFromString("require-authme: typo");
        assertThrows(Messages.Problem.class, () -> WorldSettings.requireAuthMe(config, true, ""));
    }

    @Test
    void switchAcceptsYamlBooleansAndQuotedValuesAndRejectsMistakes() throws Exception {
        var config = new YamlConfiguration();
        assertTrue(WorldSettings.enabled(config));
        for (String value : List.of("off", "'off'", "OFF", "false", "\"false\"")) {
            config.loadFromString("plugin: " + value);
            assertFalse(WorldSettings.enabled(config));
        }
        for (String value : List.of("on", "'on'", "true", "\"true\"")) {
            config.loadFromString("plugin: " + value);
            assertTrue(WorldSettings.enabled(config));
        }
        config.set("plugin", "of");
        assertThrows(Messages.Problem.class, () -> WorldSettings.enabled(config));
    }

    @Test
    void exactDimensionsApplyToBothEndsHologramsScansAndRepairs() throws Exception {
        var cfg = new YamlConfiguration();
        cfg.loadFromString("build-size: 200");
        var area = WorldSettings.read(cfg).limit();
        assertEquals(-100, area.minX());
        assertEquals(99, area.maxZ());
        var json = com.google.gson.JsonParser.parseString("""
            {"label":"Area","cells":[[99,0,99,"stone",-100,0,-100]],
             "holograms":[{"id":"h","x":99.5,"y":1,"z":-100,"lines":["ok"]}]}
            """).getAsJsonObject();
        assertEquals(BuildArea.READ_LIMIT + 1, Plan.parse(json, area).size());
        assertThrows(Messages.Problem.class, () -> Plan.parse(json, BuildArea.parse("199")));
        json.getAsJsonArray("holograms").get(0).getAsJsonObject().addProperty("x",100);
        assertThrows(Messages.Problem.class, () -> Plan.parse(json, area));
        json.remove("holograms");
        json.getAsJsonArray("cells").get(0).getAsJsonArray().set(4, new com.google.gson.JsonPrimitive(-101));
        assertThrows(Messages.Problem.class, () -> Plan.parse(json, area));
        var small = BuildArea.parse("5x4");
        assertTrue(area.covers(small));
        assertFalse(small.covers(area));
        assertEquals(new Plan.Box(-2, -5, -2, 5, 11, 4, Plan.RECONNECT),
                Plan.reconnect("test", 0, 0, 0, small).sections().getFirst().boxes().getFirst());
        assertThrows(Messages.Problem.class, () -> small.check(new Plan.Box(2, 0, 1, 2, 1, 1, Plan.RECONNECT)));
        assertEquals(new BuildArea(401, 200), BuildArea.parse("401 × 200"));
        for (var bad : List.of("0", "402", "200x0", "-1", "3.5", "10x20x3", "50foo", "")) {
            cfg.set("build-size", bad);
            assertThrows(Messages.Problem.class, () -> WorldSettings.read(cfg), bad);
        }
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
