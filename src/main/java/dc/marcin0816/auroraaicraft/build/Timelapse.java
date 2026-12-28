package dc.marcin0816.auroraaicraft.build;

import dc.marcin0816.auroraaicraft.config.WorldSettings;
import dc.marcin0816.auroraaicraft.i18n.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/**
 * Records block placements from builds and replays them only via packets to the watching player.
 * The server world and other players are never changed by playback.
 */
public final class Timelapse {
    public static final int MAX_SAVED = 12;
    private static final int CLEAR_PER_TICK = 6_000;
    private static final int PLAY_PER_TICK = 4_000;
    private static final int RESTORE_PER_TICK = 16_384;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private enum Stage { IDLE, CLEARING, PLAYING, RESTORING }

    private final Plugin plugin;
    private final World world;
    private final Messages messages;
    private final Consumer<String> announce;
    private final Path folder;
    private final int cx, floor, cz;
    private boolean enabled;
    private List<Timeline.Snapshot> saved;
    private Timeline open;

    private Stage stage = Stage.IDLE;
    private Player viewer;
    private Timeline.Snapshot showing;
    private BlockData[] paletteData;
    private List<Long> positions = List.of();
    private int clearIndex, restoreIndex, cursor;
    private long startNanos, targetMs;
    private boolean orbit;
    private Location returnPos;
    private double orbitX, orbitZ, orbitY, orbitR, orbitTargetY;

    public Timelapse(Plugin plugin, World world, WorldSettings.Origin origin, Messages messages,
                     Consumer<String> announce, boolean enabled) {
        this.plugin = plugin;
        this.world = world;
        this.messages = messages;
        this.announce = announce;
        this.cx = origin.x();
        this.floor = origin.y();
        this.cz = origin.z();
        String dir = world.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
        this.folder = plugin.getDataFolder().toPath().resolve("timelapses").resolve(dir);
        this.enabled = enabled;
    }

    public boolean enabled() { return enabled; }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) flush();
    }

    /** Called on main thread after Studio.start accepts a plan. */
    public void batchStarted(String label, boolean continuing) {
        if (!enabled) return;
        if (open == null || !continuing) {
            flush();
            open = new Timeline(world.getName(), label, cx, floor, cz);
        }
    }

    /** Records a placed block relative to origin (main thread). */
    public void record(int x, int y, int z, String blockData) {
        if (enabled && open != null) open.record(x, y, z, blockData, System.currentTimeMillis());
    }

    /** Finishes and saves any open recording. Blocks no longer being placed become playable immediately. */
    public void flush() {
        Timeline session = open;
        open = null;
        if (session == null || session.isEmpty()) return;
        session.close();
        Timeline.Snapshot snap = session.snapshot();
        if (saved == null) loadSaved();
        saved.removeIf(s -> s.created() == snap.created());
        saved.add(0, snap);
        while (saved.size() > MAX_SAVED) saved.removeLast();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> writeSnapshot(snap));
    }

    public List<Timeline.Snapshot> list() {
        flush();
        if (saved == null) loadSaved();
        return List.copyOf(saved);
    }

    public String labelLine(Timeline.Snapshot s, int number) {
        return messages.text("timelapse.item", number, s.label(), s.events().size(),
                TIME_FMT.format(Instant.ofEpochMilli(s.created())));
    }

    public void start(Player player, Integer indexOneBased, int seconds, boolean orbitMode) {
        require(seconds >= 2 && seconds <= 120, "timelapse.seconds");
        List<Timeline.Snapshot> items = list();
        require(!items.isEmpty(), "timelapse.none");
        int index = indexOneBased == null ? 0 : indexOneBased - 1;
        require(index >= 0 && index < items.size(), "timelapse.range", items.size());
        stopPlayback(false);

        Timeline.Snapshot snap = items.get(index);
        viewer = player;
        showing = snap;
        targetMs = seconds * 1_000L;
        orbit = orbitMode;
        returnPos = orbitMode ? player.getLocation() : null;
        paletteData = new BlockData[snap.palette().size()];
        for (int i = 0; i < paletteData.length; i++) {
            try {
                paletteData[i] = Bukkit.createBlockData(snap.palette().get(i));
            } catch (RuntimeException ex) {
                paletteData[i] = Material.AIR.createBlockData();
            }
        }
        Set<Long> unique = new HashSet<>();
        for (Timeline.Event e : snap.events()) unique.add(pack(e.x(), e.y(), e.z()));
        positions = new ArrayList<>(unique);
        clearIndex = restoreIndex = cursor = 0;

        Timeline.Bounds b = snap.bounds();
        orbitX = cx + (b.minX() + b.maxX()) / 2.0 + 0.5;
        orbitZ = cz + (b.minZ() + b.maxZ()) / 2.0 + 0.5;
        double spanXZ = Math.hypot(b.maxX() - b.minX() + 1, b.maxZ() - b.minZ() + 1);
        orbitR = Math.clamp(spanXZ * 0.78, 14, 85);
        orbitY = Math.min(world.getMaxHeight() - 3.0,
                floor + b.maxY() + Math.max(12.0, (b.maxY() - b.minY() + 1) * 0.65 + orbitR * 0.35));
        orbitTargetY = floor + b.minY() + (b.maxY() - b.minY()) * 0.4;
        stage = Stage.CLEARING;
    }

    public boolean playing() { return stage != Stage.IDLE; }

    /** Main thread, every tick while designer is in this studio world. */
    public void tick() {
        if (stage == Stage.IDLE) return;
        if (viewer == null || !viewer.isOnline() || viewer.getWorld() != world) {
            stopPlayback(false);
            return;
        }
        switch (stage) {
            case CLEARING -> {
                int end = Math.min(positions.size(), clearIndex + CLEAR_PER_TICK);
                BlockData air = Material.AIR.createBlockData();
                for (int i = clearIndex; i < end; i++) {
                    long key = positions.get(i);
                    viewer.sendBlockChange(world.getBlockAt(cx + xOf(key), floor + yOf(key), cz + zOf(key)).getLocation(), air);
                }
                clearIndex = end;
                if (clearIndex >= positions.size()) {
                    stage = Stage.PLAYING;
                    startNanos = System.nanoTime();
                    announce.accept(messages.text("timelapse.started", showing.label(),
                            showing.events().size(), targetMs / 1000));
                }
            }
            case PLAYING -> {
                long elapsed = (System.nanoTime() - startNanos) / 1_000_000L;
                double progress = Math.min(1.0, (double) elapsed / targetMs);
                long timelineNow = showing.startOffsetMs() + (long) (showing.durationMs() * progress);
                int due = showing.indexAt(timelineNow);
                List<Timeline.Event> events = showing.events();
                Map<Long, Integer> batch = new LinkedHashMap<>();
                int i = cursor;
                while (i < due) {
                    Timeline.Event e = events.get(i);
                    long key = pack(e.x(), e.y(), e.z());
                    if (!batch.containsKey(key) && batch.size() >= PLAY_PER_TICK) break;
                    batch.put(key, e.palette());
                    i++;
                }
                cursor = i;
                for (Map.Entry<Long, Integer> entry : batch.entrySet()) {
                    long key = entry.getKey();
                    viewer.sendBlockChange(world.getBlockAt(cx + xOf(key), floor + yOf(key), cz + zOf(key)).getLocation(),
                            paletteData[entry.getValue()]);
                }
                if (orbit) {
                    double theta = progress * 2.0 * Math.PI - Math.PI / 2.0;
                    double camX = orbitX + Math.cos(theta) * orbitR;
                    double camZ = orbitZ + Math.sin(theta) * orbitR;
                    double dx = orbitX - camX, dz = orbitZ - camZ;
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    float pitch = (float) Math.clamp(Math.toDegrees(Math.atan2(orbitY - orbitTargetY, Math.hypot(dx, dz))),
                            5, 65);
                    viewer.teleport(new Location(world, camX, orbitY, camZ, yaw, pitch));
                }
                if (cursor >= events.size() && progress >= 1.0) stage = Stage.RESTORING;
            }
            case RESTORING -> {
                int end = Math.min(positions.size(), restoreIndex + RESTORE_PER_TICK);
                List<BlockState> states = new ArrayList<>(end - restoreIndex);
                for (int i = restoreIndex; i < end; i++) {
                    long key = positions.get(i);
                    states.add(world.getBlockAt(cx + xOf(key), floor + yOf(key), cz + zOf(key)).getState());
                }
                if (!states.isEmpty()) viewer.sendBlockChanges(states);
                restoreIndex = end;
                if (restoreIndex >= positions.size()) finishPlayback();
            }
            default -> { }
        }
    }

    public void stopPlayback(boolean notify) {
        if (stage == Stage.IDLE) return;
        Player p = viewer;
        if (p != null && p.isOnline() && p.getWorld() == world) {
            for (int from = 0; from < positions.size(); from += RESTORE_PER_TICK) {
                int end = Math.min(positions.size(), from + RESTORE_PER_TICK);
                List<BlockState> states = new ArrayList<>(end - from);
                for (int i = from; i < end; i++) {
                    long key = positions.get(i);
                    states.add(world.getBlockAt(cx + xOf(key), floor + yOf(key), cz + zOf(key)).getState());
                }
                if (!states.isEmpty()) p.sendBlockChanges(states);
            }
            if (orbit && returnPos != null) p.teleport(returnPos);
            if (notify) announce.accept(messages.text("timelapse.stopped"));
        }
        clearState();
    }

    /** Synchronous save on shutdown only; runtime saves happen asynchronously. */
    public void close() {
        stopPlayback(false);
        Timeline session = open;
        open = null;
        if (session != null && !session.isEmpty()) {
            session.close();
            writeSnapshot(session.snapshot());
        }
    }

    private void finishPlayback() {
        Player p = viewer;
        if (p != null && p.isOnline() && orbit && returnPos != null) p.teleport(returnPos);
        clearState();
        announce.accept(messages.text("timelapse.done"));
    }

    private void clearState() {
        stage = Stage.IDLE;
        viewer = null;
        showing = null;
        paletteData = null;
        positions = List.of();
        returnPos = null;
    }

    private void loadSaved() {
        saved = new ArrayList<>();
        if (!Files.isDirectory(folder)) return;
        try (var files = Files.list(folder)) {
            for (Path p : files.filter(f -> f.getFileName().toString().matches("\\d{10,16}\\.json\\.gz"))
                    .sorted(Comparator.comparing((Path f) -> f.getFileName().toString()).reversed()).limit(MAX_SAVED).toList()) {
                try {
                    Timeline.Snapshot s = Timeline.decode(Files.readAllBytes(p));
                    saved.add(s);
                } catch (Exception ignored) {
                    // Skip incomplete or foreign files; never break studio startup.
                }
            }
        } catch (IOException ignored) { }
        saved.sort((a, b) -> Long.compare(b.created(), a.created()));
    }

    private void writeSnapshot(Timeline.Snapshot snap) {
        try {
            Files.createDirectories(folder);
            String fileName = snap.created() + ".json.gz";
            Path target = folder.resolve(fileName);
            if (Files.exists(target)) return;
            Path tmp = Files.createTempFile(folder, ".tl-", ".tmp");
            try {
                Files.write(tmp, snap.toBytes());
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(tmp);
            }
            pruneFiles();
        } catch (IOException e) {
            plugin.getLogger().warning(messages.text("timelapse.saveError", e.getMessage()));
        }
    }

    private void pruneFiles() {
        if (!Files.isDirectory(folder)) return;
        try (var files = Files.list(folder)) {
            List<Path> all = files.filter(f -> f.getFileName().toString().matches("\\d{10,16}\\.json\\.gz"))
                    .sorted(Comparator.comparing((Path f) -> f.getFileName().toString()).reversed()).toList();
            for (int i = MAX_SAVED; i < all.size(); i++) Files.deleteIfExists(all.get(i));
        } catch (IOException ignored) { }
    }

    static long pack(int x, int y, int z) {
        return ((long) (x + 512) & 0x3FFL) | (((long) (z + 512) & 0x3FFL) << 10) | (((long) (y + 512) & 0x3FFL) << 20);
    }

    static int xOf(long key) { return (int) (key & 0x3FFL) - 512; }
    static int zOf(long key) { return (int) ((key >> 10) & 0x3FFL) - 512; }
    static int yOf(long key) { return (int) ((key >> 20) & 0x3FFL) - 512; }
}
