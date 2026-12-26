package dc.marcin0816.auroraaicraft.model;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Coordinates are relative to the configured centre and the top block of the ground.
 */
public record Plan(String label, List<Section> sections, List<Hologram.Edit> holograms, int size) {
    static final int LIMIT = 150_000;
    private static final Pattern ID = Pattern.compile("(?:minecraft:)?[a-z0-9_]{1,80}");
    public static final Placement RECONNECT = new Placement("reconnect", List.of(), null);

    public record Section(String label, String labelEn, List<Box> boxes) {
        public String title(Messages messages) {
            return messages.language().equals("en") ? labelEn : label;
        }
    }

    public record Stack(int slot, String item, int count) {
    }

    public record Placement(String block, List<Stack> items, String mob) {
    }

    public record Box(int x, int y, int z, int dx, int dy, int dz, Placement placement) {
        public int volume() {
            return dx * dy * dz;
        }
    }

    public static Plan reconnect(String label, int x, int y, int z, BuildArea area) {
        area.check(x, y, z);
        int left = Math.max(area.minX(), x - 8), bottom = Math.max(-8, y - 5), north = Math.max(area.minZ(), z - 8);
        Box box = new Box(left, bottom, north, Math.min(area.maxX(), x + 8) - left + 1,
                Math.min(128, y + 5) - bottom + 1, Math.min(area.maxZ(), z + 8) - north + 1, RECONNECT);
        return new Plan(label, List.of(new Section(label, label, List.of(box))), List.of(), box.volume());
    }

    public static Plan parse(JsonObject input, BuildArea area) {
        String title = label(input, "label");
        List<Hologram.Edit> holograms = new ArrayList<>();
        if (input.has("holograms")) {
            require(input.get("holograms").isJsonArray(), "holo.options");
            var array = input.getAsJsonArray("holograms");
            require(array.size() <= Hologram.LIMIT, "holo.limit");
            Set<String> ids = new HashSet<>();
            for (var element : array) {
                require(element.isJsonObject(), "holo.options");
                var edit = Hologram.Edit.parse(element.getAsJsonObject(), area);
                require(ids.add(edit.id()), "holo.duplicate");
                holograms.add(edit);
            }
        }
        JsonArray sections = new JsonArray();
        if (input.has("sections")) sections = input.getAsJsonArray("sections");
        else if (input.has("cells")) sections.add(input);
        require((!sections.isEmpty() || !holograms.isEmpty()) && sections.size() <= 80, "plan.sections");
        List<Section> steps = new ArrayList<>();
        int count = 0, stacks = 0;
        for (JsonElement element : sections) {
            JsonObject step = element.getAsJsonObject();
            require(step == input || !step.has("holograms"), "holo.options");
            List<Box> boxes = new ArrayList<>();
            for (JsonElement row : step.getAsJsonArray("cells")) {
                JsonArray cell = row.getAsJsonArray();
                require(cell.size() == 4 || cell.size() == 5 || cell.size() == 7, "plan.cell");
                int x = number(cell.get(0)), y = number(cell.get(1)), z = number(cell.get(2));
                boolean single = cell.size() != 7;
                int x2 = single ? x : number(cell.get(4));
                int y2 = single ? y : number(cell.get(5));
                int z2 = single ? z : number(cell.get(6));
                area.check(x, y, z);
                area.check(x2, y2, z2);
                require(cell.get(3).isJsonPrimitive() && cell.get(3).getAsJsonPrimitive().isString(), "plan.block");
                String block = cell.get(3).getAsString();
                require(!block.isBlank() && block.length() < 384, "plan.block");
                Placement placement = cell.size() == 5 ? configured(block, cell.get(4))
                        : new Placement(block, List.of(), null);
                stacks += placement.items.size();
                require(stacks <= 4096, "plan.stacks");
                Box box = new Box(Math.min(x, x2), Math.min(y, y2), Math.min(z, z2),
                        Math.abs(x2 - x) + 1, Math.abs(y2 - y) + 1, Math.abs(z2 - z) + 1, placement);
                count += box.volume();
                require(count <= LIMIT, "plan.large");
                boxes.add(box);
            }
            require(!boxes.isEmpty(), "plan.empty");
            String name = label(step, "label");
            steps.add(new Section(name, step.has("labelEn") ? label(step, "labelEn") : name, boxes));
        }
        return new Plan(title, List.copyOf(steps), List.copyOf(holograms), count + holograms.size());
    }

    private static Placement configured(String block, JsonElement options) {
        require(options.isJsonObject() && options.getAsJsonObject().size() == 1, "plan.options");
        JsonObject data = options.getAsJsonObject();
        if (data.has("mob")) return new Placement(block, List.of(), id(data.get("mob")));
        require(data.has("items") && data.get("items").isJsonArray(), "plan.options");
        JsonArray items = data.getAsJsonArray("items");
        require(!items.isEmpty() && items.size() <= 27, "plan.items");
        List<Stack> contents = new ArrayList<>();
        Set<Integer> slots = new HashSet<>();
        for (JsonElement element : items) {
            require(element.isJsonObject(), "plan.items");
            JsonObject entry = element.getAsJsonObject();
            require(Set.of("slot", "item", "count").containsAll(entry.keySet()), "plan.items");
            int slot = number(entry.get("slot"));
            int count = entry.has("count") ? number(entry.get("count")) : 1;
            require(slot >= 0 && slot < 27 && slots.add(slot) && count >= 1 && count <= 64, "plan.items");
            contents.add(new Stack(slot, id(entry.get("item")), count));
        }
        return new Placement(block, List.copyOf(contents), null);
    }

    private static String id(JsonElement value) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                && ID.matcher(value.getAsString()).matches(), "plan.id");
        return value.getAsString().replace("minecraft:", "");
    }

    public static int number(JsonElement n) {
        require(n != null && n.isJsonPrimitive() && n.getAsJsonPrimitive().isNumber(), "plan.integer");
        try {
            return n.getAsBigDecimal().intValueExact();
        } catch (ArithmeticException e) {
            throw new Messages.Problem("plan.integer");
        }
    }

    private static String label(JsonObject input, String key) {
        require(input.has(key) && input.get(key).isJsonPrimitive()
                && input.getAsJsonPrimitive(key).isString(), "plan.label");
        String label = input.get(key).getAsString().strip();
        require(!label.isEmpty() && label.length() <= 80 && label.chars().noneMatch(Character::isISOControl), "plan.length");
        return label;
    }

    public static void require(boolean valid, String key, Object... args) {
        if (!valid) throw new Messages.Problem(key, args);
    }
}
