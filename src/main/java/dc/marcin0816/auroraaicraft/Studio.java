package dc.marcin0816.auroraaicraft;

import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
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

    private record Change(Block block, BlockData before, BlockData after) {
    }

    private static final class Run {
        final Plan plan;
        final Map<String, BlockData> palette = new HashMap<>();
        final Deque<Change> previous;
        int section, box, index, done, skipped;
        Deque<Change> journal;

        Run(Plan plan, Deque<Change> previous) {
            this.plan = plan;
            this.previous = previous;
            for (var stage : plan.sections())
                for (var item : stage.boxes()) {
                    palette.computeIfAbsent(item.block(), name -> {
                        BlockData data;
                        try {
                            data = Bukkit.createBlockData(name.contains(":") ? name : "minecraft:" + name);
                        } catch (IllegalArgumentException ex) {
                            throw new Messages.Problem("error.block", name);
                        }
                        String type = data.getMaterial().getKey().getKey();
                        require(!type.endsWith("command_block") && !Set.of("structure_block", "jigsaw", "structure_void",
                                        "end_portal", "end_gateway", "nether_portal", "spawner", "trial_spawner",
                                        "tnt", "lava", "fire", "soul_fire", "sculk_catalyst").contains(type),
                                "error.forbidden", type);
                        require(!(data.createBlockState() instanceof TileState), "error.tile", type);
                        return data;
                    });
                    require(palette.size() <= 1024, "error.palette");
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

    void tick() {
        if (!running()) return;
        long deadline = System.nanoTime() + 3_000_000;
        int budget = undo == null ? speed : Math.max(100, speed);
        for (int i = 0; i < budget && System.nanoTime() < deadline; i++) {
            if (undo != null) {
                Change c = undo.pop();
                if (c.block.getBlockData().equals(c.after)) c.block.setBlockData(c.before, false);
                else conflicts++;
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
            BlockData next = run.palette.get(b.block());
            BlockData old = target.getBlockData();
            if (!old.equals(next)) {
                if (target.getState(false) instanceof TileState) run.skipped++;
                else {
                    if (run.journal == null || run.journal != history.peek()) {
                        run.journal = new ArrayDeque<>();
                        history.push(run.journal);
                        while (history.size() > 6) history.removeLast();
                    }
                    target.setBlockData(next, false);
                    run.journal.push(new Change(target, old, next));
                }
            }
            run.done++;
            if (++run.index == b.volume()) {
                run.index = 0;
                if (++run.box == stage.boxes().size()) {
                    run.box = 0;
                    if (++run.section == run.plan.sections().size()) {
                        jobs.pop();
                        paused = !jobs.isEmpty();
                        announce.accept(messages.text("build.done", run.plan.label())
                                + (run.skipped > 0 ? " " + messages.text("build.preserved", run.skipped) : "")
                                + " " + messages.text(paused ? "build.continue" : "build.feedback"));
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
        Plan.checkPoint(x, y, z);
        Plan.checkPoint(x + dx - 1, y + dy - 1, z + dz - 1);
        Map<String, Integer> palette = new LinkedHashMap<>();
        List<int[]> runs = new ArrayList<>();
        int[] last = {-1, 0};
        for (int j = 0; j < dy; j++)
            for (int k = 0; k < dz; k++)
                for (int i = 0; i < dx; i++) {
                    String data = block(x + i, y + j, z + k).getBlockData().getAsString(true);
                    int id = palette.computeIfAbsent(data, ignored -> palette.size());
                    if (last[0] != id) {
                        last = new int[]{id, 0};
                        runs.add(last);
                    }
                    last[1]++;
                }
        return Map.of("palette", palette.keySet(), "runs", runs);
    }
}
