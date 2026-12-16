package dc.marcin0816.auroraaicraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates are relative to the configured centre and the top block of the ground.
 */
record Plan(String label, List<Section> sections, int size) {
    static final int LIMIT = 150_000;

    record Section(String label, String labelEn, List<Box> boxes) {
        String title(Messages messages) {
            return messages.language().equals("en") ? labelEn : label;
        }
    }

    record Box(int x, int y, int z, int dx, int dy, int dz, String block) {
        int volume() {
            return dx * dy * dz;
        }
    }

    static Plan parse(JsonObject input) {
        String title = label(input, "label");
        JsonArray sections = new JsonArray();
        if (input.has("sections")) sections = input.getAsJsonArray("sections");
        else sections.add(input);
        require(sections.size() > 0 && sections.size() <= 80, "plan.sections");
        List<Section> steps = new ArrayList<>();
        int count = 0;
        for (JsonElement element : sections) {
            JsonObject step = element.getAsJsonObject();
            List<Box> boxes = new ArrayList<>();
            for (JsonElement row : step.getAsJsonArray("cells")) {
                JsonArray cell = row.getAsJsonArray();
                require(cell.size() == 4 || cell.size() == 7, "plan.cell");
                int x = number(cell.get(0)), y = number(cell.get(1)), z = number(cell.get(2));
                boolean single = cell.size() == 4;
                int x2 = single ? x : number(cell.get(4));
                int y2 = single ? y : number(cell.get(5));
                int z2 = single ? z : number(cell.get(6));
                checkPoint(x, y, z);
                checkPoint(x2, y2, z2);
                require(cell.get(3).isJsonPrimitive() && cell.get(3).getAsJsonPrimitive().isString(), "plan.block");
                String block = cell.get(3).getAsString();
                require(!block.isBlank() && block.length() < 384, "plan.block");
                Box box = new Box(Math.min(x, x2), Math.min(y, y2), Math.min(z, z2),
                        Math.abs(x2 - x) + 1, Math.abs(y2 - y) + 1, Math.abs(z2 - z) + 1, block);
                count += box.volume();
                require(count <= LIMIT, "plan.large");
                boxes.add(box);
            }
            require(!boxes.isEmpty(), "plan.empty");
            String name = label(step, "label");
            steps.add(new Section(name, step.has("labelEn") ? label(step, "labelEn") : name, boxes));
        }
        return new Plan(title, steps, count);
    }

    static void checkPoint(int x, int y, int z) {
        require(x >= -128 && x <= 128 && z >= -128 && z <= 128 && y >= -8 && y <= 128,
                "plan.bounds");
    }

    static int number(JsonElement n) {
        require(n.isJsonPrimitive() && n.getAsJsonPrimitive().isNumber(), "plan.integer");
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

    static void require(boolean valid, String key, Object... args) {
        if (!valid) throw new Messages.Problem(key, args);
    }
}
