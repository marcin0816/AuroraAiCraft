package dc.marcin0816.auroraaicraft;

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

import static dc.marcin0816.auroraaicraft.Plan.require;

/**
 * All world access, including undo, stays on the Paper thread.
 */
final class Studio {
    private final World world;
    private final int cx, floor, cz, speed;
    private final Consumer<String> announce;
    private final Messages messages;
    private final Deque<Run> jobs = new ArrayDeque<>();
    private final Deque<Deque<Change>> history = new ArrayDeque<>();
    private Deque<Change> undo;
    private boolean paused;
    private int conflicts;

    private record Change(Block block, BlockData before, BlockData after, BlockSpec tile) {
        boolean restore() {
            if (tile == null ? !block.getBlockData().equals(after) : !tile.prepareRemoval(block)) return false;
            block.setBlockData(before, BlockSpec.physics(after) || BlockSpec.physics(before));
            return true;
        }
    }

    private final class Run {
        final Plan plan;
        final Map<Plan.Placement, BlockSpec> palette = new HashMap<>();
        final Deque<Change> previous;
        int section, box, index, done, skipped;
        Deque<Change> journal;

        Run(Plan plan, Deque<Change> previous) {
            this.plan = plan;
            this.previous = previous;
            int tiles = 0;
            for (var stage : plan.sections())
                for (var box : stage.boxes()) {
                    if (box.placement().equals(Plan.RECONNECT)) continue;
                    BlockSpec spec = palette.computeIfAbsent(box.placement(), p -> BlockSpec.parse(p, world));
                    require(palette.size() <= 1024, "error.palette");
                    if (spec.tile()) tiles += box.volume();
                    require(tiles <= 1024, "error.tiles");
                }
        }

        void record(Change change) {
            if (journal == null || journal != history.peek()) {
                journal = new ArrayDeque<>();
                history.push(journal);
                while (history.size() > 6) history.removeLast();
            }
            journal.push(change);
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
                if (!repair && spec.tile()) {
                    try {
                        spec.initialize(target);
                    } catch (RuntimeException e) {
                        target.setBlockData(old, false);
                        throw e;
                    }
                }
                record(new Change(target, old, next, !repair && spec.tile() ? spec : null));
            } else if (!Connections.supported(next)) {
                if (!placement.items().isEmpty() || placement.mob() != null) skipped++;
                return;
            }

            for (BlockFace face : Connections.SIDES) {
                Block neighbor = target.getRelative(face);
                if (Math.abs(neighbor.getX() - cx) > 128 || Math.abs(neighbor.getZ() - cz) > 128) continue;
                BlockData before = neighbor.getBlockData();
                BlockData after = Connections.towards(before, face.getOppositeFace(), next);
                if (!before.equals(after)) {
                    neighbor.setBlockData(after, false);
                    record(new Change(neighbor, before, after, null));
                }
            }
        }
    }

    Studio(World world, int cx, int floor, int cz, int speed, Messages messages, Consumer<String> announce) {
        require(floor >= world.getMinHeight() + 8 && floor < world.getMaxHeight() - 128, "config.floor");
        require(cx >= -29_999_800 && cx <= 29_999_800 && cz >= -29_999_800 && cz <= 29_999_800,
                "config.center");
        this.messages = messages;
        this.world = world;
        this.cx = cx;
        this.floor = floor;
        this.cz = cz;
        this.speed = Math.clamp(speed, 1, 150);
        this.announce = announce;
    }

    Location lookout() {
        return new Location(world, cx + 0.5, floor + 23.5, cz + 42.5, 180, 25);
    }

    private Block block(int x, int y, int z) {
        return world.getBlockAt(cx + x, floor + y, cz + z);
    }

    private List<Integer> position(Location l) {
        return List.of(l.getBlockX() - cx, l.getBlockY() - floor, l.getBlockZ() - cz);
    }

    boolean busy() {
        return undo != null || !jobs.isEmpty();
    }

    boolean running() {
        return busy() && !paused;
    }

    void pause() {
        if (busy()) paused = true;
    }

    void reconnect(Player player) {
        Location pos = player.getLocation();
        start(Plan.reconnect(messages.text("build.reconnect"), pos.getBlockX() - cx, pos.getBlockY() - floor,
                pos.getBlockZ() - cz), false, false);
    }

    void start(Plan plan, boolean replace, boolean interrupt) {
        require(undo == null, "undo.wait");
        require(jobs.isEmpty() || replace || (interrupt && paused && jobs.size() == 1), "build.busy");
        Run run = new Run(plan, history.peek()); // Validate the entire palette before replacing a pending plan.
        if (replace) jobs.clear();
        jobs.push(run);
        paused = false;
        announce.accept(messages.text("build.start", plan.label(), plan.size()));
    }

    void control(String action) {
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
                undo = history.pop();
                conflicts = 0;
                paused = false;
                announce.accept(messages.text("undo.start", undo.size()));
            }
            default -> throw new Messages.Problem("error.action");
        }
    }

    void tick(boolean awaitingReply) {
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
            var stage = run.plan.sections().get(run.section);
            if (run.box == 0 && run.index == 0)
                announce.accept((run.section + 1) + "/" + run.plan.sections().size() + " • " + stage.title(messages));
            Plan.Box b = stage.boxes().get(run.box);
            int n = run.index;
            Block target = block(b.x() + n % b.dx(), b.y() + n / (b.dx() * b.dz()), b.z() + n / b.dx() % b.dz());
            run.place(target, b.placement());
            run.done++;
            if (++run.index == b.volume()) {
                run.index = 0;
                if (++run.box == stage.boxes().size()) {
                    run.box = 0;
                    if (++run.section == run.plan.sections().size()) {
                        jobs.pop();
                        paused = !jobs.isEmpty();
                        String hint = paused ? " " + messages.text("build.continue")
                                : awaitingReply ? "" : " " + messages.text("build.feedback");
                        announce.accept(messages.text(awaitingReply ? "build.stageDone" : "build.done", run.plan.label())
                                + (run.skipped > 0 ? " " + messages.text("build.preserved", run.skipped) : "")
                                + hint);
                        return;
                    }
                }
            }
        }
    }

    String progress() {
        if (!busy()) return messages.text("status.ready");
        String prefix = paused ? messages.text("status.paused") + " • " : "";
        if (undo != null) return prefix + messages.text("status.undo", undo.size());
        Run run = jobs.getFirst();
        return prefix + run.plan.sections().get(run.section).title(messages) + " • " + (run.done * 100 / run.plan.size()) + "%";
    }

    Map<String, Object> context(Player p) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("world", world.getName());
        state.put("language", messages.language());
        state.put("origin", List.of(cx, floor, cz));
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

    Map<String, Object> scan(JsonObject args) {
        int x = Plan.number(args.get("x")), y = Plan.number(args.get("y")), z = Plan.number(args.get("z"));
        int dx = Plan.number(args.get("dx")), dy = Plan.number(args.get("dy")), dz = Plan.number(args.get("dz"));
        require(dx > 0 && dx <= 257 && dy > 0 && dy <= 137 && dz > 0 && dz <= 257 && dx * dy * dz <= 32768, "error.scan");
        boolean inspect = args.has("details") && args.get("details").getAsBoolean();
        require(!inspect || dx * dy * dz <= 256, "error.details");
        Plan.checkPoint(x, y, z);
        Plan.checkPoint(x + dx - 1, y + dy - 1, z + dz - 1);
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
