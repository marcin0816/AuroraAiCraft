package dc.marcin0816.auroraaicraft.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** JSON validation is independent of the Bukkit thread and of the current player's locale. */
public record Hologram(String id, double x, double y, double z, List<String> lines, String color, double scale,
                boolean shadow, String background, String billboard, double range) {
    public static final int LIMIT = 64;
    private static final Set<String> FIELDS = Set.of("action", "id", "x", "y", "z", "lines", "color", "scale",
            "shadow", "background", "billboard", "range");

    public record Edit(String id, Hologram value) {
        public static Edit parse(JsonObject input, BuildArea area) {
            String id = string(input, "id", "");
            require(id.matches("[a-z0-9_-]{1,48}"), "holo.id");
            String action = string(input, "action", "upsert");
            if (action.equals("remove")) {
                require(input.size() == 2, "holo.options");
                return new Edit(id, null);
            }
            require(action.equals("upsert") && FIELDS.containsAll(input.keySet()), "holo.options");
            require(input.has("lines") && input.get("lines").isJsonArray(), "holo.lines");
            var array = input.getAsJsonArray("lines");
            require(!array.isEmpty() && array.size() <= 8, "holo.lines");
            var lines = new ArrayList<String>();
            for (JsonElement line : array) {
                require(line.isJsonPrimitive() && line.getAsJsonPrimitive().isString(), "holo.lines");
                String s = line.getAsString();
                require(s.length() <= 96 && s.chars().noneMatch(c -> Character.isISOControl(c) || c == '§'),
                        "holo.lines");
                lines.add(s);
            }
            require(lines.stream().anyMatch(s -> !s.isBlank()), "holo.lines");
            String color = string(input, "color", "#FFFFFF");
            String background = string(input, "background", "#40000000");
            String billboard = string(input, "billboard", "center");
            require(color.matches("#[0-9a-fA-F]{6}") && background.matches("#[0-9a-fA-F]{8}")
                    && Set.of("center", "fixed", "vertical", "horizontal").contains(billboard), "holo.options");
            require(!input.has("shadow") || input.get("shadow").isJsonPrimitive()
                    && input.getAsJsonPrimitive("shadow").isBoolean(), "holo.options");
            return new Edit(id, new Hologram(id, number(input, "x", area.minX(), Math.nextDown(area.maxX() + 1.0), null),
                    number(input, "y", -8, 128, null), number(input, "z", area.minZ(), Math.nextDown(area.maxZ() + 1.0), null),
                    List.copyOf(lines), color, number(input, "scale", 0.25, 4, 1.0),
                    !input.has("shadow") || input.get("shadow").getAsBoolean(), background, billboard,
                    number(input, "range", 1, 128, 48.0)));
        }
    }

    private static String string(JsonObject input, String key, String fallback) {
        if (!input.has(key)) return fallback;
        var value = input.get(key);
        require(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString(), "holo.options");
        return value.getAsString();
    }

    private static double number(JsonObject input, String key, double min, double max, Double fallback) {
        if (!input.has(key) && fallback != null) return fallback;
        var value = input.get(key);
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber(), "holo.options");
        double n = value.getAsDouble();
        require(n >= min && n <= max, "holo.options");
        return n;
    }
}
