package dc.marcin0816.auroraaicraft.build;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.BuildTarget;
import dc.marcin0816.auroraaicraft.model.Hologram;
import dc.marcin0816.auroraaicraft.model.Plan;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Short-lived preview of one validated plan. Never writes blocks, the world index or undo history. */
public final class Preview implements AutoCloseable {
    private final Player owner;
    private final BuildTarget target;
    private final Plan plan;
    private final List<TextDisplay> ghosts = new ArrayList<>();
    private final List<Location> outline = new ArrayList<>();
    private final List<List<Object>> collisions = new ArrayList<>();
    private final List<Hologram> suggestions = new ArrayList<>();
    private final long deadline = System.nanoTime() + 60_000_000_000L;
    private int occupied;

    Preview(Player owner, BuildTarget target, Plan source, Map<Plan.Placement, BlockSpec> palette,
            List<Hologram> saved, boolean suggest, Messages messages) {
        this.owner = owner;
        this.target = target;
        int blocks = source.size() - source.holograms().size();
        require(blocks <= BuildArea.READ_LIMIT, "preview.large");
        var ids = new HashSet<String>();
        saved.forEach(h -> ids.add(h.id()));
        source.holograms().forEach(e -> ids.add(e.id()));
        int[] min = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] max = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (var section : source.sections()) {
            for (var box : section.boxes()) {
                var spec = palette.get(box.placement());
                if (suggest && spec != null && box.volume() == 1 && suggestions.size() < 8 &&
                        ids.size() < Hologram.LIMIT && source.holograms().size() + suggestions.size() < Hologram.LIMIT)
                    suggest(box, spec.data().getMaterial(), ids, messages);
                for (int i = 0; i < box.volume(); i++) {
                    int x = box.x() + i % box.dx(), y = box.y() + i / (box.dx() * box.dz());
                    int z = box.z() + i / box.dx() % box.dz();
                    Location loc = at(x, y, z);
                    require(loc.isChunkLoaded(), "preview.unloaded");
                    var block = loc.getBlock();
                    if (spec != null && !block.getType().isAir() && !block.getBlockData().equals(spec.data())) {
                        occupied++;
                        if (collisions.size() < 20)
                            collisions.add(List.of(x, y, z, block.getType().getKey().getKey()));
                    }
                }
                min[0] = Math.min(min[0], box.x());
                min[1] = Math.min(min[1], box.y());
                min[2] = Math.min(min[2], box.z());
                max[0] = Math.max(max[0], box.x() + box.dx());
                max[1] = Math.max(max[1], box.y() + box.dy());
                max[2] = Math.max(max[2], box.z() + box.dz());
            }
        }
        if (blocks > 0) outline(min, max);
        var edits = new ArrayList<>(source.holograms());
        suggestions.forEach(h -> edits.add(new Hologram.Edit(h.id(), h)));
        for (var edit : edits) {
            Hologram h = edit.value();
            if (h != null) require(at(h.x(), h.y(), h.z()).isChunkLoaded(), "preview.unloaded");
        }
        plan = new Plan(source.label(), source.sections(), List.copyOf(edits), blocks + edits.size());
    }

    private void suggest(Plan.Box box, Material material, Set<String> ids, Messages messages) {
        String kind = switch (material) {
            case ENCHANTING_TABLE -> "enchant";
            case BARREL -> "pickup";
            default -> null;
        };
        if (kind == null || box.y() > 125) return;
        String id = kind + "_" + box.x() + "_" + box.y() + "_" + box.z();
        if (ids.add(id)) suggestions.add(new Hologram(id, box.x() + .5, box.y() + 2.2, box.z() + .5,
                List.of(messages.text("preview." + kind)), "#FFFFFF", 1, true, "#40000000", "center", 48));
    }

    private Location at(double x, double y, double z) {
        var o = target.origin();
        return new Location(owner.getWorld(), o.get(0) + x, o.get(1) + y, o.get(2) + z);
    }

    private void outline(int[] min, int[] max) {
        for (int axis = 0; axis < 3; axis++) {
            int steps = Math.min(16, max[axis] - min[axis]);
            for (int side = 0; side < 4; side++) {
                int b = (axis + 1) % 3, c = (axis + 2) % 3;
                double[] p = new double[3];
                p[b] = (side & 1) == 0 ? min[b] : max[b];
                p[c] = (side & 2) == 0 ? min[c] : max[c];
                for (int n = 0; n <= steps; n++) {
                    p[axis] = min[axis] + (max[axis] - min[axis]) * (double) n / steps;
                    outline.add(at(p[0], p[1], p[2]));
                }
            }
        }
    }

    public Map<String, Object> show(Plugin plugin, Messages messages) {
        for (var edit : plan.holograms()) {
            Hologram h = edit.value();
            if (h == null) continue;
            var display = owner.getWorld().spawn(at(h.x(), h.y(), h.z()), TextDisplay.class, d -> {
                d.setVisibleByDefault(false);
                d.setPersistent(false);
                Holograms.style(d, h);
            });
            ghosts.add(display);
            owner.showEntity(plugin, display);
        }
        draw();
        int labels = plan.holograms().size(), blocks = plan.size() - labels;
        owner.sendMessage(messages.text("preview.summary", plan.label(), blocks, labels, occupied));
        if (!collisions.isEmpty()) owner.sendMessage(messages.text("preview.collisions", collisions));
        return Map.of("blocks", blocks, "holograms", labels, "occupied", occupied,
                "collisions", collisions, "suggestions", suggestions);
    }

    public void draw() {
        outline.forEach(loc -> owner.spawnParticle(Particle.END_ROD, loc, 1, 0, 0, 0, 0));
    }

    public boolean current(BuildTarget live) {
        return System.nanoTime() < deadline && target.equals(live);
    }

    public Plan plan() { return plan; }

    @Override
    public void close() {
        ghosts.forEach(TextDisplay::remove);
        ghosts.clear();
    }
}
