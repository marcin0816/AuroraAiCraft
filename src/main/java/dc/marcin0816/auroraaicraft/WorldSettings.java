package dc.marcin0816.auroraaicraft;

import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dc.marcin0816.auroraaicraft.Plan.require;

record WorldSettings(String world, Set<String> allowed, Origin fallback, Map<String, Origin> origins,
                     BuildArea limit) {
    record Origin(int x, int y, int z) {
        List<Integer> coordinates() {
            return List.of(x, y, z);
        }
    }

    static boolean enabled(ConfigurationSection config) {
        Object value = config.get("plugin", true);
        if (value instanceof Boolean flag) return flag;
        return switch (value.toString().strip().toLowerCase(java.util.Locale.ROOT)) {
            case "on", "true" -> true;
            case "off", "false" -> false;
            default -> throw new Messages.Problem("config.switch");
        };
    }

    static WorldSettings read(ConfigurationSection config) {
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

    boolean auto() {
        return world.equalsIgnoreCase("auto");
    }

    boolean accepts(String name) {
        return (auto() || world.equals(name)) && (allowed.isEmpty() || allowed.contains(name));
    }

    Origin origin(String name) {
        return origins.getOrDefault(name, fallback);
    }
}
