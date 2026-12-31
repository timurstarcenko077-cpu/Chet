package dev.wrench.module.combat;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.util.EntityKind;
import dev.wrench.util.FriendManager;
import dev.wrench.util.TargetFilter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ThreadLocalRandom;

/** Hits whatever is under the crosshair. It never turns the camera. */
public final class TriggerBot extends Module {
    /** Players, Animals (every non-hostile mob) or both. */
    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", TargetFilter.OPTIONS));
    private final BoolSetting invisible = add(new BoolSetting("Invisible", false));
    private final BoolSetting ignoreFriends = add(new BoolSetting("Ignore friends", true));
    private final ModeSetting timing = add(new ModeSetting("Timing", "Cooldown", "Cooldown", "CPS"));
    private final NumberSetting cooldown = add(new NumberSetting("Cooldown", 0.95, 0.5, 1.0, 0.01));
    private final NumberSetting cpsMin = add(new NumberSetting("CPS min", 8, 1, 20, 1));
    private final NumberSetting cpsMax = add(new NumberSetting("CPS max", 12, 1, 20, 1));
    private final BoolSetting swing = add(new BoolSetting("Swing hand", true));
    private final BoolSetting pauseUsing = add(new BoolSetting("Pause while eating", true));

    private long nextAttackAt;

    public TriggerBot() {
        super("TriggerBot", Category.COMBAT, GLFW.GLFW_KEY_UNKNOWN);
        cooldown.visibleWhen(() -> timing.is("Cooldown"));
        cpsMin.visibleWhen(() -> timing.is("CPS"));
        cpsMax.visibleWhen(() -> timing.is("CPS"));
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (pauseUsing.on() && p.isUsingItem()) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) return;

        Entity e = hit.getEntity();
        if (!(e instanceof LivingEntity le) || !allowed(p, le)) return;
        if (!timingReady(p)) return;

        mc.interactionManager.attackEntity(p, le);
        if (swing.on()) p.swingHand(Hand.MAIN_HAND);

        double lo = Math.min(cpsMin.d(), cpsMax.d());
        double hi = Math.max(cpsMin.d(), cpsMax.d());
        double cps = lo + (hi - lo) * ThreadLocalRandom.current().nextDouble();
        nextAttackAt = System.currentTimeMillis() + (long) (1000.0 / Math.max(1.0, cps));
    }

    private boolean timingReady(ClientPlayerEntity p) {
        if (timing.is("Cooldown")) return p.getAttackCooldownProgress(0.5f) >= cooldown.f();
        return System.currentTimeMillis() >= nextAttackAt;
    }

    private boolean allowed(ClientPlayerEntity p, LivingEntity le) {
        if (le == p || !le.isAlive() || le.isSpectator() || le.getHealth() <= 0f) return false;
        if (le.isInvisible() && !invisible.on()) return false;
        if (ignoreFriends.on() && EntityKind.of(le) == EntityKind.PLAYER && FriendManager.isFriend(le.getName().getString())) return false;
        return TargetFilter.kindAllowed(targets.get(), EntityKind.of(le));
    }
}
