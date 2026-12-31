package dev.wrench.module.movement;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;

public final class Sprint extends Module {
    public Sprint() {
        super("Sprint", Category.MOVEMENT, GLFW.GLFW_KEY_UNKNOWN);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || p.isSprinting()) return;
        if (!mc.options.forwardKey.isPressed() || p.isSneaking() || p.isUsingItem() || p.horizontalCollision) return;
        if (p.getHungerManager().getFoodLevel() <= 6) return;
        p.setSprinting(true);
    }
}
