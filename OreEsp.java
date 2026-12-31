package dev.wrench.module.visual;

import dev.wrench.core.setting.BoolSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

import java.util.IdentityHashMap;
import java.util.Map;

/** Ore finder: marks ores through walls. It does not make terrain see-through. */
public final class OreEsp extends BlockEspModule {
    private static final String[] NAMES = {"Coal", "Iron", "Copper", "Gold", "Redstone", "Lapis", "Diamond", "Emerald", "Quartz", "Debris"};
    private static final int[] COLORS = {0xFFB0B0B0, 0xFFE0B090, 0xFFE07B39, 0xFFFFD700, 0xFFFF3030,
            0xFF3060FF, 0xFF40E0FF, 0xFF40FF70, 0xFFF0F0F0, 0xFFA0522D};
    private static final boolean[] DEFAULT_ON = {false, false, false, true, false, false, true, true, false, true};

    private final BoolSetting[] toggles = new BoolSetting[NAMES.length];
    private final Map<Block, Integer> index = new IdentityHashMap<>();

    public OreEsp() {
        super("XRay", 24, 40);
        for (int i = 0; i < NAMES.length; i++) toggles[i] = add(new BoolSetting(NAMES[i], DEFAULT_ON[i]));

        put(0, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE);
        put(1, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
        put(2, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE);
        put(3, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE);
        put(4, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
        put(5, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
        put(6, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        put(7, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE);
        put(8, Blocks.NETHER_QUARTZ_ORE);
        put(9, Blocks.ANCIENT_DEBRIS);
    }

    private void put(int i, Block... blocks) {
        for (Block b : blocks) index.put(b, i);
    }

    @Override
    protected int colorOf(BlockState s) {
        Integer i = index.get(s.getBlock());
        return i != null && toggles[i].on() ? COLORS[i] : 0;
    }
}
