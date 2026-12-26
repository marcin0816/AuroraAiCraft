package dc.marcin0816.auroraaicraft.build;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.Plan;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Nameable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.loot.Lootable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Validated on the Paper thread before the first block of a plan is written. */
record BlockSpec(BlockData data, boolean tile, Map<Integer, ItemStack> items, EntityType mob) {
    private static final Set<String> FORBIDDEN = Set.of("structure_block", "jigsaw", "structure_void",
            "end_portal", "end_gateway", "nether_portal", "trial_spawner", "tnt", "sculk_catalyst",
            "command_block_minecart", "test_block", "test_instance_block");
    private static final Set<String> LIVESTOCK = Set.of("pig", "cow", "sheep", "chicken", "rabbit", "mooshroom",
            "goat", "horse", "donkey", "llama", "camel", "bee");

    private static boolean allowed(String id) {
        return !id.endsWith("command_block") && !FORBIDDEN.contains(id);
    }

    static BlockSpec parse(Plan.Placement placement, World world) {
        String name = placement.block();
        BlockData data;
        try {
            data = Bukkit.createBlockData(name.contains(":") ? name : "minecraft:" + name);
        } catch (IllegalArgumentException ex) {
            throw new Messages.Problem("error.block", name);
        }
        String type = data.getMaterial().getKey().getKey();
        require(allowed(type), "error.forbidden", type);
        BlockState state = data.createBlockState();
        boolean tile = state instanceof TileState;
        require(!tile || state instanceof Container || state instanceof CreatureSpawner
                        || state instanceof EnchantingTable || state instanceof DaylightDetector
                        || state instanceof Comparator || state instanceof EnderChest || state instanceof Bell
                        || state instanceof Campfire || state instanceof Beacon,
                "error.tile", type);
        require(placement.mob() == null || state instanceof CreatureSpawner, "error.mobBlock");
        EntityType mob = null;
        if (state instanceof CreatureSpawner) {
            String id = placement.mob() == null ? "pig" : placement.mob();
            require(LIVESTOCK.contains(id), "error.mob", id);
            mob = Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(id));
            require(mob != null, "error.mob", id);
        }
        if (placement.items().isEmpty()) return new BlockSpec(data, tile, Map.of(), mob);
        require(state instanceof Container, "error.container", type);
        Inventory inv = ((Container) state).getSnapshotInventory();
        Map<Integer, ItemStack> stacks = new HashMap<>();
        for (var entry : placement.items()) {
            String id = entry.item();
            ItemType item = Registry.ITEM.get(NamespacedKey.minecraft(id));
            require(item != null && item != ItemType.AIR && allowed(id) && world.isEnabled(item), "error.item", id);
            require(entry.slot() < inv.getSize(), "error.slot", type, entry.slot());
            require(entry.count() <= Math.min(item.getMaxStackSize(), inv.getMaxStackSize()), "error.count", id);
            if (state instanceof Furnace && entry.slot() == 1) require(item.isFuel(), "error.fuel", id);
            stacks.put(entry.slot(), item.createItemStack(entry.count()));
        }
        return new BlockSpec(data, true, Map.copyOf(stacks), null);
    }

    static boolean physics(BlockData data) {
        return data.getMaterial() == Material.LAVA || data.getMaterial() == Material.FIRE
                || data.getMaterial() == Material.SOUL_FIRE;
    }

    void initialize(Block target) {
        if (mob == null && items.isEmpty()) return;
        BlockState state = target.getState();
        if (mob != null) ((CreatureSpawner) state).setSpawnedType(mob);
        else {
            Inventory inv = ((Container) state).getSnapshotInventory();
            items.forEach((slot, stack) -> inv.setItem(slot, stack.clone()));
        }
        require(state.update(false, false), "error.initialize");
    }

    // BlockData equality alone cannot detect items moved by the player or a working hopper.
    boolean prepareRemoval(Block block) {
        if (!(block.getState() instanceof TileState state)) return false;
        BlockData current = state.getBlockData();
        // A detector updates its output on its own. Inverting it is a player edit.
        if (data instanceof org.bukkit.block.data.type.DaylightDetector placed
                && current instanceof org.bukkit.block.data.type.DaylightDetector live) {
            if (placed.isInverted() != live.isInverted()) return false;
        } else if (!data.equals(current)) return false;
        if (!state.getPersistentDataContainer().isEmpty()
                || state instanceof Nameable named && named.customName() != null
                || state instanceof Lockable lock && lock.isLocked()
                || state instanceof Lootable loot && loot.getLootTable() != null) return false;
        if (state instanceof CreatureSpawner spawner) return spawner.getSpawnedType() == mob;
        if (state instanceof Beacon beacon) return beacon.getPrimaryEffect() == null && beacon.getSecondaryEffect() == null;
        if (state instanceof Campfire fire) {
            for (int i = 0; i < fire.getSize(); i++) if (fire.getItem(i) != null) return false;
        }
        if (state instanceof BrewingStand stand && stand.getFuelLevel() > 0) return false;
        if (state instanceof Container container) {
            Inventory inv = container.getSnapshotInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                if (state instanceof Crafter crafter && crafter.isSlotDisabled(i)) return false;
                ItemStack actual = inv.getItem(i);
                if (actual != null && actual.isEmpty()) actual = null;
                if (!Objects.equals(actual, items.get(i))) return false;
            }
            if (!items.isEmpty()) {
                // Removing a filled block can drop its inventory even with physics disabled.
                inv.clear();
                return container.update(false, false);
            }
        }
        return true;
    }

    static void describe(Block block, int x, int y, int z, List<Map<String, Object>> details) {
        BlockState state = block.getState();
        if (state instanceof CreatureSpawner spawner) {
            EntityType type = spawner.getSpawnedType();
            if (type != null) details.add(Map.of("x", x, "y", y, "z", z, "mob", type.getKey().getKey()));
        } else if (state instanceof Container container) {
            if (state instanceof Lootable loot && loot.getLootTable() != null) return;
            Inventory inv = container.getSnapshotInventory();
            List<Plan.Stack> stacks = new ArrayList<>();
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack != null && !stack.isEmpty())
                    stacks.add(new Plan.Stack(i, stack.getType().getKey().getKey(), stack.getAmount()));
            }
            details.add(Map.of("x", x, "y", y, "z", z, "items", stacks));
        }
    }
}
