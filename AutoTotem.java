package dev.wrench.module.combat;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;

/** Moves a totem from the inventory into the offhand when health reaches the configured threshold. */
public final class AutoTotem extends Module {
    private final NumberSetting health = add(new NumberSetting("Health threshold", 8.0, 1.0, 20.0, 0.5));
    private int cooldown;

    public AutoTotem() {
        super("AutoTotem", Category.COMBAT, GLFW.GLFW_KEY_UNKNOWN);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null) return;
        if (cooldown > 0) { cooldown--; return; }
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (mc.player.getHealth() > health.f()) return;

        // Player inventory indices 0-35 map to handler slots 9-44; hotbar is 36-44.
        for (int inventorySlot = 0; inventorySlot < mc.player.getInventory().size(); inventorySlot++) {
            if (!mc.player.getInventory().getStack(inventorySlot).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int handlerSlot = inventorySlot < 9 ? 36 + inventorySlot : inventorySlot;
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, handlerSlot,
                    40, SlotActionType.SWAP, mc.player);
            cooldown = 4;
            return;
        }
    }
}
