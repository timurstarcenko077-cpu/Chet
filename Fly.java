package dev.wrench.module.movement;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;

public final class Fly extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "Motion", "Motion", "Vanilla"));
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.5, 0.1, 3.0, 0.1));
    private final NumberSetting vertical = add(new NumberSetting("Vertical", 0.4, 0.1, 2.0, 0.1));

    public Fly() {
        super("Fly", Category.MOVEMENT, GLFW.GLFW_KEY_G);
        vertical.visibleWhen(() -> mode.is("Motion"));
    }

    @Override public String suffix() { return mode.get(); }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || p.isSpectator()) return;

        if (mode.is("Vanilla")) {
            var abilities = p.getAbilities();
            abilities.allowFlying = true;
            abilities.flying = true;
            abilities.setFlySpeed((float) (speed.d() * 0.1));
            return;
        }

        double forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        double strafe = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
        double vx = 0.0;
        double vz = 0.0;
        if (forward != 0 || strafe != 0) {
            double rad = Math.toRadians(p.getYaw());
            double x = -Math.sin(rad) * forward + Math.cos(rad) * strafe;
            double z = Math.cos(rad) * forward + Math.sin(rad) * strafe;
            double len = Math.hypot(x, z);
            vx = x / len * speed.d();
            vz = z / len * speed.d();
        }
        double vy = mc.options.jumpKey.isPressed() ? vertical.d() : mc.options.sneakKey.isPressed() ? -vertical.d() : 0.0;
        p.setVelocity(vx, vy, vz);
    }

    @Override
    protected void onDisable() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p != null && !p.isCreative() && !p.isSpectator()) {
            var abilities = p.getAbilities();
            abilities.flying = false;
            abilities.allowFlying = false;
            abilities.setFlySpeed(0.05f);
        }
    }
}
