package dev.wrench.module.movement;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.lwjgl.glfw.GLFW;

/** Tells the server the player is on the ground once the fall gets long enough to hurt. */
public final class NoFall extends Module {
    private final NumberSetting distance = add(new NumberSetting("Fall distance", 2.5, 1.0, 10.0, 0.5));

    public NoFall() {
        super("NoFall", Category.MOVEMENT, GLFW.GLFW_KEY_UNKNOWN);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.getNetworkHandler() == null || p.isOnGround() || p.isSpectator()) return;
        if (p.fallDistance > distance.d()) {
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, p.horizontalCollision));
            p.fallDistance = 0;
        }
    }
}
