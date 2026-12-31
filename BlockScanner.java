package dev.wrench.util;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Scans the blocks around the player one horizontal layer per tick, so a big radius never causes a lag spike. */
public final class BlockScanner {
    private List<BlockPos> current = List.of();
    private List<BlockPos> next = new ArrayList<>();
    private BlockPos origin = BlockPos.ORIGIN;
    private int layer;
    private int radius = -1;

    /** Matches of the last finished scan, nearest first. */
    public List<BlockPos> hits() { return current; }

    public void reset() {
        current = List.of();
        next = new ArrayList<>();
        layer = 0;
        radius = -1;
    }

    public void tick(World w, BlockPos center, int r, Predicate<BlockState> test) {
        if (r != radius) {
            radius = r;
            layer = 0;
        }
        if (layer == 0) {
            origin = center;
            next = new ArrayList<>();
        }
        int y = origin.getY() - radius + layer;
        if (!w.isOutOfHeightLimit(y)) {
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    pos.set(origin.getX() + dx, y, origin.getZ() + dz);
                    if (next.size() < 4000 && test.test(w.getBlockState(pos))) next.add(pos.toImmutable());
                }
            }
        }
        if (++layer > 2 * radius) {
            BlockPos o = origin;
            next.sort(Comparator.comparingDouble(b -> b.getSquaredDistance(o)));
            current = next;
            next = new ArrayList<>();
            layer = 0;
        }
    }
}
