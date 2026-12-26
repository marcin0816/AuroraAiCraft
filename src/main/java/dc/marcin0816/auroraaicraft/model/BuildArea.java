package dc.marcin0816.auroraaicraft.model;

import java.util.Map;
import java.util.regex.Pattern;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Inclusive block coordinates. Even sides have the extra block on the negative side. */
public record BuildArea(int width, int depth) {
    static final int MAX_SIDE = 401;
    public static final int READ_LIMIT = 40_000;
    public static final BuildArea LEGACY = new BuildArea(257, 257);
    public static final BuildArea LARGEST = new BuildArea(MAX_SIDE, MAX_SIDE);
    private static final Pattern SIZE = Pattern.compile("([1-9][0-9]{0,2})(?:\\s*[xX×]\\s*([1-9][0-9]{0,2}))?");

    public BuildArea {
        require(width >= 1 && width <= MAX_SIDE && depth >= 1 && depth <= MAX_SIDE, "area.invalid");
    }

    public static BuildArea parse(String text) {
        var m = SIZE.matcher(text.strip());
        require(m.matches(), "area.invalid");
        int x = Integer.parseInt(m.group(1));
        return new BuildArea(x, m.group(2) == null ? x : Integer.parseInt(m.group(2)));
    }

    public int minX() { return -width / 2; }
    public int minZ() { return -depth / 2; }
    public int maxX() { return minX() + width - 1; }
    public int maxZ() { return minZ() + depth - 1; }

    public boolean covers(BuildArea other) {
        return width >= other.width && depth >= other.depth;
    }

    public boolean contains(double x, double z) {
        return x >= minX() && x < maxX() + 1 && z >= minZ() && z < maxZ() + 1;
    }

    public void check(double x, double y, double z) {
        require(contains(x, z) && y >= -8 && y <= 128, "plan.bounds", minX(), maxX(), minZ(), maxZ());
    }

    public void check(Plan.Box box) {
        check(box.x(), box.y(), box.z());
        check(box.x() + box.dx() - 1, box.y() + box.dy() - 1, box.z() + box.dz() - 1);
    }

    public void check(Hologram label) {
        if (label != null) check(label.x(), label.y(), label.z());
    }

    public Map<String, Integer> describe(BuildArea limit) {
        return Map.of("width", width, "depth", depth, "minX", minX(), "maxX", maxX(),
                "minZ", minZ(), "maxZ", maxZ(), "maxWidth", limit.width, "maxDepth", limit.depth);
    }

    @Override public String toString() { return width + "×" + depth; }
}
