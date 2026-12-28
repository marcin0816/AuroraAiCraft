package dc.marcin0816.auroraaicraft.build;

import dc.marcin0816.auroraaicraft.config.WorldSettings;
import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.BuildTarget;
import dc.marcin0816.auroraaicraft.model.Hologram;
import dc.marcin0816.auroraaicraft.model.Plan;

import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.Consumer;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/**
 * All world access, including undo, stays on the Paper thread.
 */
public final class Studio {
    private final World world;
    private final int cx, floor, cz, speed;
    private final Consumer<String> announce;
    private final Messages messages;
    private final Holograms holograms;
    private final Timelapse timelapse;
    private final WorldSettings.Origin origin;
    private final BuildArea limit;
    private BuildArea area;
    private final Deque<Run> jobs = new ArrayDeque<>();
    private record Journal(BuildArea area, Deque<Change> changes) {}
    private final Deque<Journal> history = new ArrayDeque<>();
    private Deque<Change> undo;
    private boolean paused;
    private int conflicts;

    interface Change {
        boolean restore();
    }

    private record BlockChange(Block block, BlockData before, BlockData after, BlockSpec tile) implements Change {
        public boolean restore() {
            if (tile == null ? !block.getBlockData().equals(after) : !tile.prepareRemoval(block)) return false;
            block.setBlockData(before, BlockSpec.physics(after) || BlockSpec.physics(before));
            return true;
        }
    }

    private final class Run {
        final Plan plan;
        final Map<Plan.Placement, BlockSpec> palette = new HashMap<>();
        final Journal previous;
        int section, box, index, done, skipped, hologram;
        Journal journal;

        Run(Plan plan, Journal previous) {
            this.plan = plan;
            this.previous = previous;
            holograms.validate(plan.holograms(), area);
            int tiles = 0;
            for (var stage : plan.sections())
                for (var box : stage.boxes()) {
                    area.check(box);
                    if (box.placement().equals(Plan.RECONNECT)) continue;
                    BlockSpec spec = palette.computeIfAbsent(box.placement(), p -> BlockSpec.parse(p, world));
                    require(palette.size() <= 1024, "error.palette");
                    if (spec.tile()) tiles += box.volume();
                    require(tiles <= 1024, "error.tiles");
                }
        }

        void record(Change change) {
            if (change == null) return;
            if (journal == null || journal != history.peek()) {
                journal = newJournal();
            }
            journal.changes().push(change);
        }

        void place(Block target, Plan.Placement placement) {
            BlockData old = target.getBlockData();
            boolean repair = placement.equals(Plan.RECONNECT);
            if (repair && !Connections.supported(old)) return;
            BlockSpec spec = palette.get(placement);
            BlockData next = Connections.shape(target, repair ? old : spec.data());
            if (!old.equals(next)) {
                if (!repair && target.getState(false) instanceof TileState) {
                    skipped++;
                    return;
                }
                target.setBlockData(next, BlockSpec.physics(next) || BlockSpec.physics(old));
                timelapse.record(target.getX() - cx, target.getY() - floor, target.getZ() - cz, next.getAsString(true));
                if (!repair && spec.tile()) {
                    try {
                        spec.initialize(target);
                    } catch (RuntimeException e) {
                        target.setBlockData(old, false);
                        throw e;
                    }
                }
                record(new BlockChange(target, old, next, !repair && spec.tile() ? spec : null));
            } else if (!Connections.supported(next)) {
                if (!placement.items().isEmpty() || placement.mob() != null) skipped++;
                return;
            }

            for (BlockFace face : Connections.SIDES) {
                Block neighbor = target.getRelative(face);
                if (!area.contains(neighbor.getX() - cx, neighbor.getZ() - cz)) continue;
                BlockData before = neighbor.getBlockData();
                BlockData after = Connections.towards(before, face.getOppositeFace(), next);
                if (!before.equals(after)) {
                    neighbor.setBlockData(after, false);
                    record(new BlockChange(neighbor, before, after, null));
                    timelapse.record(neighbor.getX() - cx, neighbor.getY() - floor, neighbor.getZ() - cz, after.getAsString(true));
                }
            }
        }

        void next() {
            if (section == plan.sections().size()) {
                record(holograms.apply(plan.holograms().get(hologram)));
                hologram++;
            } else {
                var stage = plan.sections().get(section);
                if (box == 0 && index == 0)
                    announce.accept((section + 1) + "/" + plan.sections().size() + " • " + stage.title(messages));
                Plan.Box b = stage.boxes().get(box);
                Block target = block(b.x() + index % b.dx(), b.y() + index / (b.dx() * b.dz()),
                        b.z() + index / b.dx() % b.dz());
                place(target, b.placement());
                if (++index == b.volume()) {
                    index = 0;
                    if (++box == stage.boxes().size()) {
                        box = 0;
                        section++;
                    }
                }
            }
            done++;
        }
    }

    public Studio(World world, WorldSettings.Origin origin, int speed, Messages messages, Consumer<String> announce,
           Holograms holograms, BuildArea limit, Timelapse timelapse) {
        int cx = origin.x(), floor = origin.y(), cz = origin.z();
        require(floor >= world.getMinHeight() + 8 && floor < world.getMaxHeight() - 128, "config.floor");
        require(Math.abs((long) cx) <= 29_999_800 && Math.abs((long) cz) <= 29_999_800 &&
                Math.abs((long) cx + limit.minX()) < 30_000_000 && Math.abs((long) cx + limit.maxX()) < 30_000_000 &&
                Math.abs((long) cz + limit.minZ()) < 30_000_000 && Math.abs((long) cz + limit.maxZ()) < 30_000_000,
                "config.center");
        this.area = this.limit = limit;
        this.messages = messages;
        this.holograms = holograms;
        this.timelapse = timelapse;
        this.origin = origin;
        this.world = world;
        this.cx = cx;
        this.floor = floor;
        this.cz = cz;
        this.speed = Math.clamp(speed, 1, 150);
        this.announce = announce;
    }

    public WorldSettings.Origin origin() {
        return origin;
    }

    private Journal newJournal() {
        Journal journal = new Journal(area, new ArrayDeque<>());
        history.push(journal);
        while (history.size() > 6) history.removeLast();
        return journal;
    }

    public List<Hologram> labels() {
        return holograms.list();
    }

    public Timelapse timelapse() {
        return timelapse;
    }

    public BuildArea area() { return area; }

    public String areaInfo() {
        return messages.text("area.status", area, area.minX(), area.maxX(), area.minZ(), area.maxZ(), limit);
    }

    public void resize(String size) {
        require(!busy(), "chat.busy");
        var next = size.equals("reset") ? limit : BuildArea.parse(size);
        require(limit.covers(next), "area.limit", limit);
        area = next;
    }

    public Preview preview(Player player, BuildTarget target, Plan plan, boolean suggest) {
        require(!busy(), "chat.busy");
        Run checked = new Run(plan, null);
        return new Preview(player, target, plan, checked.palette, labels(), suggest, messages);
    }

    public void edit(Hologram.Edit edit) {
        require(!busy(), "chat.busy");
        holograms.validate(List.of(edit), area);
        Change change = holograms.apply(edit);
        if (change != null) newJournal().changes().push(change);
    }

    public Location lookout() {
        return new Location(world, cx + 0.5, floor + 23.5, cz + 42.5, 180, 25);
    }

    private Block block(int x, int y, int z) {
        return world.getBlockAt(cx + x, floor + y, cz + z);
    }

    private List<Integer> position(Location l) {
        return List.of(l.getBlockX() - cx, l.getBlockY() - floor, l.getBlockZ() - cz);
    }

    public boolean busy() {
        return undo != null || !jobs.isEmpty();
    }

    public boolean running() {
        return busy() && !paused;
    }

    public void pause() {
        if (busy()) paused = true;
    }

    public void reconnect(Player player) {
        Location pos = player.getLocation();
        start(Plan.reconnect(messages.text("build.reconnect"), pos.getBlockX() - cx, pos.getBlockY() - floor,
                pos.getBlockZ() - cz, area), false, false);
    }

    public void start(Plan plan, boolean replace, boolean interrupt) {
        require(undo == null, "undo.wait");
        require(jobs.isEmpty() || replace || (interrupt && paused && jobs.size() == 1), "build.busy");
        Run run = new Run(plan, history.peek()); // Validate the entire palette before replacing a pending plan.
        boolean continuing = !jobs.isEmpty() && !replace;
        if (replace) jobs.clear();
        jobs.push(run);
        timelapse.batchStarted(plan.label(), continuing);
        paused = false;
        announce.accept(messages.text("build.start", plan.label(), plan.size()));
    }

    public void control(String action) {
        switch (action) {
            case "pause" -> {
                pause();
                announce.accept(messages.text(busy() ? "build.pause" : "build.idle"));
            }
            case "resume" -> {
                require(busy(), "build.noTask");
                paused = false;
                announce.accept(messages.text("build.resume"));
            }
            case "cancel" -> {
                require(undo == null, "undo.control");
                jobs.clear();
                paused = false;
                announce.accept(messages.text("build.cancel"));
            }
            case "undo" -> {
                require(undo == null, "undo.active");
                if (!jobs.isEmpty()) {
                    Run active = jobs.getFirst();
                    // A completed correction can sit above a still-paused job in the undo stack.
                    if (history.peek() == active.journal || history.peek() == active.previous || history.isEmpty())
                        jobs.pop();
                    if (history.peek() == active.previous || history.isEmpty()) {
                        paused = !jobs.isEmpty();
                        announce.accept(messages.text("build.empty"));
                        return;
                    }
                }
                require(!history.isEmpty(), "undo.empty");
                require(area.covers(history.peek().area()), "area.undo", history.peek().area());
                undo = history.pop().changes();
                conflicts = 0;
                paused = false;
                announce.accept(messages.text("undo.start", undo.size()));
            }
            default -> throw new Messages.Problem("error.action");
        }
        if (!busy()) timelapse.flush();
    }

    public void tick(boolean awaitingReply) {
        if (!running()) return;
        long deadline = System.nanoTime() + 3_000_000;
        int budget = undo == null ? speed : Math.max(100, speed);
        for (int i = 0; i < budget && System.nanoTime() < deadline; i++) {
            if (undo != null) {
                if (!undo.getFirst().restore()) conflicts++;
                undo.pop();
                if (undo.isEmpty()) {
                    undo = null;
                    paused = !jobs.isEmpty();
                    announce.accept(messages.text("undo.done", conflicts) + (paused ? " " + messages.text("build.continue") : ""));
                    return;
                }
                continue;
            }
            Run run = jobs.getFirst();
            run.next();
            if (run.done == run.plan.size()) {
                jobs.pop();
                paused = !jobs.isEmpty();
                if (jobs.isEmpty()) timelapse.flush();
                String hint = paused ? " " + messages.text("build.continue")
                        : awaitingReply ? "" : " " + messages.text("build.feedback");
                announce.accept(messages.text(awaitingReply ? "build.stageDone" : "build.done", run.plan.label())
                        + (run.skipped > 0 ? " " + messages.text("build.preserved", run.skipped) : "")
                        + hint);
                return;
            }
        }
    }

    public String progress() {
        if (!busy()) return messages.text("status.ready");
        String prefix = paused ? messages.text("status.paused") + " • " : "";
        if (undo != null) return prefix + messages.text("status.undo", undo.size());
        Run run = jobs.getFirst();
        String title = run.section == run.plan.sections().size() ? messages.text("holo.stage")
                : run.plan.sections().get(run.section).title(messages);
        return prefix + title + " • " + (run.done * 100 / run.plan.size()) + "%";
    }

    public Map<String, Object> context(Player p) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("world", world.getName());
        state.put("language", messages.language());
        state.put("worldUuid", world.getUID().toString());
        state.put("origin", origin.coordinates());
        state.put("buildArea", area.describe(limit));
        state.put("online", p != null);
        state.put("busy", busy());
        state.put("progress", progress());
        state.put("paused", paused);
        state.put("undoSteps", history.size());
        if (p != null) {
            state.put("position", position(p.getLocation()));
            state.put("direction", p.getFacing().name());
            Block target = p.getTargetBlockExact(80);
            if (target != null) {
                state.put("target", position(target.getLocation()));
                state.put("block", target.getBlockData().getAsString(true));
            }
        }
        return state;
    }

    public Map<String, Object> scan(JsonObject args) {
        int x = Plan.number(args.get("x")), y = Plan.number(args.get("y")), z = Plan.number(args.get("z"));
        int dx = Plan.number(args.get("dx")), dy = Plan.number(args.get("dy")), dz = Plan.number(args.get("dz"));
        require(dx > 0 && dx <= area.width() && dy > 0 && dy <= 137 && dz > 0 && dz <= area.depth()
                && dx * dy * dz <= BuildArea.READ_LIMIT, "error.scan");
        boolean inspect = args.has("details") && args.get("details").getAsBoolean();
        require(!inspect || dx * dy * dz <= 256, "error.details");
        area.check(x, y, z);
        area.check(x + dx - 1, y + dy - 1, z + dz - 1);
        Map<String, Integer> palette = new LinkedHashMap<>();
        List<int[]> runs = new ArrayList<>();
        List<Map<String, Object>> details = new ArrayList<>();
        int[] last = {-1, 0};
        for (int j = 0; j < dy; j++)
            for (int k = 0; k < dz; k++)
                for (int i = 0; i < dx; i++) {
                    Block current = block(x + i, y + j, z + k);
                    if (inspect) BlockSpec.describe(current, x + i, y + j, z + k, details);
                    String data = current.getBlockData().getAsString(true);
                    int id = palette.computeIfAbsent(data, ignored -> palette.size());
                    if (last[0] != id) {
                        last = new int[]{id, 0};
                        runs.add(last);
                    }
                    last[1]++;
                }
        return inspect ? Map.of("palette", palette.keySet(), "runs", runs, "details", details)
                : Map.of("palette", palette.keySet(), "runs", runs);
    }
}
