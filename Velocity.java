package dev.wrench.module.movement;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;

/** Anti-knockback: the player ignores velocity packets the server sends about itself. See ClientPlayNetworkHandlerMixin. */
public final class Velocity extends Module {
    private static Velocity instance;

    public Velocity() {
        super("Velocity", Category.MOVEMENT, GLFW.GLFW_KEY_UNKNOWN);
        instance = this;
    }

    @Override public String suffix() { return "Cancel"; }

    public static boolean shouldCancel(int entityId) {
        Velocity i = instance;
        if (i == null || !i.isEnabled()) return false;
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        return p != null && p.getId() == entityId;
    }
}
