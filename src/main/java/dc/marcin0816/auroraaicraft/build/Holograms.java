package dc.marcin0816.auroraaicraft.build;

import dc.marcin0816.auroraaicraft.config.WorldSettings;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.Hologram;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Matrix4f;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/**
 * World PDC is the durable index, including unloaded chunks. TextDisplays are transient views:
 * a reloaded entity must match the current view or it is discarded.
 * All calls (including chunk lifecycle callbacks) run on the Paper thread.
 */
public final class Holograms {
    private static final Gson GSON = new Gson();
    private static final NamespacedKey ID = new NamespacedKey("auroraaicraft", "hologram");
    private static final NamespacedKey WORLD = new NamespacedKey("auroraaicraft", "world");
    private final Map<String, Hologram> labels = new LinkedHashMap<>();
    private final Map<String, TextDisplay> visible = new HashMap<>();
    private final World world;
    private final WorldSettings.Origin origin;
    private final NamespacedKey index;

    public Holograms(World world, WorldSettings.Origin origin) {
        this.world = world;
        this.origin = origin;
        index = new NamespacedKey("auroraaicraft", "holograms/" + world.getUID());
        byte[] bytes = world.getPersistentDataContainer().get(index, PersistentDataType.BYTE_ARRAY);
        if (bytes != null) {
            var saved = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonArray();
            require(saved.size() <= Hologram.LIMIT, "holo.limit");
            for (var entry : saved) {
                // Shrinking a build area must not invalidate previously saved displays.
                var edit = Hologram.Edit.parse(entry.getAsJsonObject(), BuildArea.LARGEST);
                require(edit.value() != null && labels.putIfAbsent(edit.id(), edit.value()) == null, "holo.options");
            }
        }
    }

    List<Hologram> list() {
        return List.copyOf(labels.values());
    }

    public boolean empty() {
        return labels.isEmpty();
    }

    void validate(List<Hologram.Edit> edits, BuildArea area) {
        var ids = new HashSet<>(labels.keySet());
        for (var edit : edits) {
            area.check(labels.get(edit.id()));
            area.check(edit.value());
            if (edit.value() == null) ids.remove(edit.id());
            else ids.add(edit.id());
            require(ids.size() <= Hologram.LIMIT, "holo.limit");
        }
    }

    Studio.Change apply(Hologram.Edit edit) {
        String id = edit.id();
        Hologram before = labels.get(id);
        if (Objects.equals(before, edit.value())) {
            if (before != null) render(before);
            return null;
        }
        set(id, edit.value());
        return () -> {
            if (!Objects.equals(labels.get(id), edit.value())) return false;
            set(id, before);
            return true;
        };
    }

    private void set(String id, Hologram next) {
        if (next == null) {
            hide(id);
            labels.remove(id);
        } else {
            require(labels.containsKey(id) || labels.size() < Hologram.LIMIT, "holo.limit");
            render(next);
            labels.put(id, next);
        }
        world.getPersistentDataContainer().set(index, PersistentDataType.BYTE_ARRAY,
                GSON.toJson(labels.values()).getBytes(StandardCharsets.UTF_8));
    }

    private Location at(Hologram h) {
        return new Location(world, origin.x() + h.x(), origin.y() + h.y(), origin.z() + h.z());
    }

    public void refresh() {
        labels.values().forEach(this::render);
    }

    public void chunk(int x, int z, boolean loaded) {
        boolean checked = false;
        for (var h : labels.values()) {
            Location pos = at(h);
            if (pos.getBlockX() >> 4 != x || pos.getBlockZ() >> 4 != z) continue;
            if (loaded && !checked && world.isChunkLoaded(x, z)) {
                // Paper can reactivate a chunk before its entities have left memory.
                for (var entity : world.getChunkAt(x, z).getEntities()) {
                    if (entity instanceof TextDisplay label) reconcile(label);
                }
                checked = true;
            }
            if (loaded) render(h);
            else hide(h.id());
        }
    }

    public void reconcile(TextDisplay label) {
        String id = label.getPersistentDataContainer().get(ID, PersistentDataType.STRING);
        if (id == null || !owns(label, id)) return;
        var target = labels.get(id);
        var current = visible.get(id);
        if (target == null || !at(target).equals(label.getLocation()) ||
                (owns(current, id) && !current.equals(label))) {
            label.remove();
        } else {
            visible.put(id, label);
            style(label, target);
        }
    }

    public void close() {
        labels.keySet().forEach(this::hide);
    }

    private boolean owns(TextDisplay entity, String id) {
        if (entity == null || !entity.isValid() || entity.getWorld() != world) return false;
        var data = entity.getPersistentDataContainer();
        return id.equals(data.get(ID, PersistentDataType.STRING))
                && world.getUID().toString().equals(data.get(WORLD, PersistentDataType.STRING));
    }

    private void hide(String id) {
        TextDisplay entity = visible.remove(id);
        if (owns(entity, id)) entity.remove();
    }

    private void render(Hologram h) {
        Location pos = at(h);
        if (!world.isChunkLoaded(pos.getBlockX() >> 4, pos.getBlockZ() >> 4)) {
            hide(h.id());
            return;
        }
        TextDisplay current = visible.get(h.id());
        if (owns(current, h.id())) {
            if (!current.getLocation().equals(pos)) require(current.teleport(pos), "holo.move");
            style(current, h);
            return;
        }
        var entity = world.spawn(pos, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.getPersistentDataContainer().set(ID, PersistentDataType.STRING, h.id());
            display.getPersistentDataContainer().set(WORLD, PersistentDataType.STRING, world.getUID().toString());
            style(display, h);
        });
        require(entity.isValid(), "holo.move");
        visible.put(h.id(), entity);
    }

    static void style(TextDisplay display, Hologram h) {
        display.text(Component.text(String.join("\n", h.lines()), TextColor.fromHexString(h.color())));
        display.setLineWidth(1024);
        display.setShadowed(h.shadow());
        display.setDefaultBackground(false);
        display.setBackgroundColor(Color.fromARGB(Integer.parseUnsignedInt(h.background().substring(1), 16)));
        display.setBillboard(Display.Billboard.valueOf(h.billboard().toUpperCase(Locale.ROOT)));
        display.setTransformationMatrix(new Matrix4f().scaling((float) h.scale()));
        display.setViewRange((float) h.range() / 64f);
    }
}
