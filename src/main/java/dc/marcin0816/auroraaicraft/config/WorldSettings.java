package dc.marcin0816.auroraaicraft.config;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;

import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

public record WorldSettings(String world, Set<String> allowed, Origin fallback, Map<String, Origin> origins,
                     BuildArea limit) {
    public record Origin(int x, int y, int z) {
        public List<Integer> coordinates() {
            return List.of(x, y, z);
        }
    }

    public static boolean enabled(ConfigurationSection config) {
        Object value = config.get("plugin", true);
        if (value instanceof Boolean flag) return flag;
        return switch (value.toString().strip().toLowerCase(java.util.Locale.ROOT)) {
            case "on", "true" -> true;
            case "off", "false" -> false;
            default -> throw new Messages.Problem("config.switch");
        };
    }

    public static boolean requireAuthMe(ConfigurationSection config, boolean onlineMode, String bindAddress) {
        Object option = config.get("require-authme", false);
        require(option instanceof Boolean, "config.authme");
        boolean authMe = (boolean) option;
        require(authMe || onlineMode || "127.0.0.1".equals(bindAddress), "config.online");
        return authMe;
    }

    public static WorldSettings read(ConfigurationSection config) {
        String world = config.getString("world", "auto").strip();
        require(!world.isBlank(), "config.world");
        Object names = config.get("allowed-worlds", List.of());
        require(names instanceof List<?> list && list.stream().allMatch(n -> n instanceof String s && !s.isBlank()),
                "config.allowed");
        var fallback = new Origin(config.getInt("center-x"), config.getInt("floor-y", 63), config.getInt("center-z"));
        var origins = new HashMap<String, Origin>();
        var section = config.getConfigurationSection("world-origins");
        require(section != null || !config.contains("world-origins"), "config.origins");
        if (section != null) section.getValues(false).forEach((name, value) -> {
            require(value instanceof List<?> l && l.size() == 3 && l.stream().allMatch(Integer.class::isInstance),
                    "config.origins");
            var xyz = (List<?>) value;
            origins.put(name, new Origin((int) xyz.get(0), (int) xyz.get(1), (int) xyz.get(2)));
        });
        // Bukkit attaches the bundled defaults even to an old config with no build-size.
        var limit = config.contains("build-size", true)
                ? BuildArea.parse(config.getString("build-size", "")) : BuildArea.LEGACY;
        return new WorldSettings(world, Set.copyOf(config.getStringList("allowed-worlds")), fallback,
                Map.copyOf(origins), limit);
    }

    public boolean auto() {
        return world.equalsIgnoreCase("auto");
    }

    public boolean accepts(String name) {
        return (auto() || world.equals(name)) && (allowed.isEmpty() || allowed.contains(name));
    }

    public Origin origin(String name) {
        return origins.getOrDefault(name, fallback);
    }
}
