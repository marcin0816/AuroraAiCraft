package dc.marcin0816.auroraaicraft.build;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.Gate;
import org.bukkit.block.data.type.GlassPane;

import java.util.List;

/** Recalculate horizontal faces without triggering physics in the rest of the build. */
final class Connections {
    static final List<BlockFace> SIDES = List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    static boolean supported(BlockData data) {
        return data instanceof Fence || data instanceof GlassPane;
    }

    static BlockData shape(Block block, BlockData source) {
        if (!supported(source)) return source;
        // The palette entry is shared by every position in a cuboid.
        MultipleFacing result = (MultipleFacing) source.clone();
        for (BlockFace face : SIDES)
            result.setFace(face, connects(source, face, block.getRelative(face).getBlockData()));
        return result;
    }

    static BlockData towards(BlockData source, BlockFace face, BlockData other) {
        if (!supported(source)) return source;
        boolean connected = connects(source, face, other);
        if (((MultipleFacing) source).hasFace(face) == connected) return source;
        MultipleFacing result = (MultipleFacing) source.clone();
        result.setFace(face, connected);
        return result;
    }

    private static boolean connects(BlockData source, BlockFace face, BlockData other) {
        Material type = other.getMaterial();
        // Paper also exposes iron/copper bars and clear panes as Fence.
        if (Tag.FENCES.isTagged(source.getMaterial())) {
            if (Tag.FENCES.isTagged(type))
                return Tag.WOODEN_FENCES.isTagged(source.getMaterial()) == Tag.WOODEN_FENCES.isTagged(type);
            if (other instanceof Gate gate)
                return gate.getFacing() != face && gate.getFacing() != face.getOppositeFace();
        } else if (Tag.WALLS.isTagged(type) || supported(other) && !Tag.FENCES.isTagged(type)) {
            return true;
        }
        return switch (type) {
            case BARRIER, CARVED_PUMPKIN, JACK_O_LANTERN, MELON, PUMPKIN -> false;
            default -> !Tag.LEAVES.isTagged(type) && !Tag.SHULKER_BOXES.isTagged(type)
                    && other.isFaceSturdy(face.getOppositeFace(), BlockSupport.FULL);
        };
    }
}
