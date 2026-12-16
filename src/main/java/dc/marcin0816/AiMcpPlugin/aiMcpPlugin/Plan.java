package dc.marcin0816.AiMcpPlugin.aiMcpPlugin;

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

    record Section(String label, List<Box> boxes) {
    }

    record Box(int x, int y, int z, int dx, int dy, int dz, String block) {
        int volume() {
            return dx * dy * dz;
        }
    }

    static Plan parse(JsonObject input) {
        String title = label(input);
        JsonArray sections = new JsonArray();
        if (input.has("sections")) sections = input.getAsJsonArray("sections");
        else sections.add(input);
        require(sections.size() > 0 && sections.size() <= 80, "Oczekuję 1–80 etapów.");
        List<Section> steps = new ArrayList<>();
        int count = 0;
        for (JsonElement element : sections) {
            JsonObject step = element.getAsJsonObject();
            List<Box> boxes = new ArrayList<>();
            for (JsonElement row : step.getAsJsonArray("cells")) {
                JsonArray cell = row.getAsJsonArray();
                require(cell.size() == 4 || cell.size() == 7, "Użyj [x,y,z,blok] lub [x,y,z,blok,x2,y2,z2].");
                int x = number(cell.get(0)), y = number(cell.get(1)), z = number(cell.get(2));
                boolean single = cell.size() == 4;
                int x2 = single ? x : number(cell.get(4));
                int y2 = single ? y : number(cell.get(5));
                int z2 = single ? z : number(cell.get(6));
                checkPoint(x, y, z);
                checkPoint(x2, y2, z2);
                require(cell.get(3).isJsonPrimitive() && cell.get(3).getAsJsonPrimitive().isString(), "Oczekuję nazwy bloku.");
                String block = cell.get(3).getAsString();
                require(!block.isBlank() && block.length() < 384, "Niepoprawny blok.");
                Box box = new Box(Math.min(x, x2), Math.min(y, y2), Math.min(z, z2),
                        Math.abs(x2 - x) + 1, Math.abs(y2 - y) + 1, Math.abs(z2 - z) + 1, block);
                count += box.volume();
                require(count <= LIMIT, "Zbyt dużo bloków. Podziel projekt na mniejsze części.");
                boxes.add(box);
            }
            require(!boxes.isEmpty(), "Pusty etap.");
            steps.add(new Section(label(step), boxes));
        }
        return new Plan(title, steps, count);
    }

    static void checkPoint(int x, int y, int z) {
        require(x >= -128 && x <= 128 && z >= -128 && z <= 128 && y >= -8 && y <= 128,
                "Poza pracownią: x,z od -128 do 128, y od -8 do 128.");
    }

    static int number(JsonElement n) {
        require(n.isJsonPrimitive() && n.getAsJsonPrimitive().isNumber(), "Wymagana liczba całkowita.");
        return n.getAsBigDecimal().intValueExact();
    }

    private static String label(JsonObject input) {
        require(input.has("label") && input.get("label").isJsonPrimitive()
                && input.getAsJsonPrimitive("label").isString(), "Podaj nazwę projektu lub etapu.");
        String label = input.get("label").getAsString().strip();
        require(!label.isEmpty() && label.length() <= 80 && label.chars().noneMatch(Character::isISOControl),
                "Nazwa musi mieć od 1 do 80 znaków.");
        return label;
    }

    static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }
}
