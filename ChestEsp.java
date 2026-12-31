package dev.wrench.module.visual;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;

public final class ChestEsp extends BlockEspModule {
    public ChestEsp() {
        super("ChestESP", 32, 48);
    }

    @Override
    protected int colorOf(BlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.CHEST) return 0xFFFFA500;
        if (b == Blocks.TRAPPED_CHEST) return 0xFFFF4040;
        if (b == Blocks.ENDER_CHEST) return 0xFFB060FF;
        if (b == Blocks.BARREL) return 0xFFC08040;
        if (b instanceof ShulkerBoxBlock) return 0xFFFF80D0;
        return 0;
    }
}
