package dev.wrench.core;

import dev.wrench.WrenchClient;
import dev.wrench.config.ProfileManager;
import dev.wrench.module.client.ClickGuiModule;
import dev.wrench.module.client.InterfaceModule;
import dev.wrench.module.combat.KillAura;
import dev.wrench.module.combat.AutoTotem;
import dev.wrench.module.combat.TriggerBot;
import dev.wrench.module.movement.Fly;
import dev.wrench.module.movement.NoFall;
import dev.wrench.module.movement.Velocity;
import dev.wrench.module.movement.Sprint;
import dev.wrench.module.visual.ChestEsp;
import dev.wrench.module.visual.ItemEsp;
import dev.wrench.module.visual.OreEsp;
import dev.wrench.module.visual.Esp;
import dev.wrench.module.visual.Fullbright;
import dev.wrench.module.visual.TargetEsp;
import dev.wrench.module.visual.TargetHudModule;
import dev.wrench.render.Overlay;
import dev.wrench.rotation.RotationEngine;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private static KillAura killAura;
    private static ClickGuiModule clickGui;
    private static TargetHudModule targetHud;

    private ModuleManager() {}

    public static List<Module> all() { return Collections.unmodifiableList(MODULES); }
    public static KillAura killAura() { return killAura; }
    public static ClickGuiModule clickGui() { return clickGui; }
    public static TargetHudModule targetHud() { return targetHud; }

    private static <M extends Module> M register(M m) {
        MODULES.add(m);
        return m;
    }

    public static synchronized void init() {
        if (!MODULES.isEmpty()) return;

        register(new InterfaceModule());
        clickGui = register(new ClickGuiModule());
        killAura = register(new KillAura());
        register(new AutoTotem());
        register(new TriggerBot());
        register(new Esp());
        register(new TargetEsp(killAura));
        register(new ItemEsp());
        register(new ChestEsp());
        register(new OreEsp());
        targetHud = register(new TargetHudModule(killAura));
        register(new Sprint());
        register(new Fly());
        register(new NoFall());
        register(new Velocity());
        register(new Fullbright());

        ClientTickEvents.START_CLIENT_TICK.register(ModuleManager::preTick);
        ClientTickEvents.END_CLIENT_TICK.register(ModuleManager::tick);
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.of(WrenchClient.MOD_ID, "overlay"),
                (ctx, tickCounter) -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    sampleKeys(mc);
                    if (mc.player == null) return;
                    Overlay.partial = tickCounter.getTickProgress(false);
                    Overlay.updateFov(mc);
                    for (Module m : MODULES) {
                        if (m.isEnabled()) guarded(m, () -> m.onHud(ctx, mc));
                    }
                });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> ProfileManager.onJoin(mc));

        ProfileManager.load(ProfileManager.DEFAULT);
    }

    public static void resetAll() {
        for (Module m : MODULES) m.resetToDefaults();
    }

    private static void preTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            RotationEngine.clearSilent();
            return;
        }
        for (Module m : MODULES) {
            if (m.isEnabled()) guarded(m, () -> m.onPreTick(mc));
        }
    }

    private static void tick(MinecraftClient mc) {
        sampleKeys(mc);
        processKeys(mc);
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) {
            if (m.isEnabled()) guarded(m, () -> m.onTick(mc));
        }
    }

    private static final boolean[] HELD = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static final boolean[] LATCH = new boolean[GLFW.GLFW_KEY_LAST + 1];

    /** Runs every frame and every tick, so even a very short tap is caught. */
    private static void sampleKeys(MinecraftClient mc) {
        long handle = mc.getWindow().getHandle();
        boolean open = mc.currentScreen == null;
        for (Module m : MODULES) sampleKey(handle, m.getKey(), open);
        sampleKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT, open);
    }

    private static void sampleKey(long handle, int k, boolean open) {
        if (k < 0 || k > GLFW.GLFW_KEY_LAST) return;
        boolean down = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
        if (down && !HELD[k] && open) LATCH[k] = true;
        HELD[k] = down;
    }

    private static void processKeys(MinecraftClient mc) {
        if (mc.currentScreen == null) {
            for (Module m : MODULES) {
                int k = m.getKey();
                if (k >= 0 && k <= GLFW.GLFW_KEY_LAST && LATCH[k]) m.toggle();
            }
            // Right Shift always opens the menu, even if its bind was changed or cleared.
            if (LATCH[GLFW.GLFW_KEY_RIGHT_SHIFT]) clickGui.toggle();
        }
        java.util.Arrays.fill(LATCH, false);
    }

    /** A module that throws is switched off instead of crashing the game. */
    private static void guarded(Module m, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            WrenchClient.LOGGER.error("Module {} failed and was disabled", m.name, e);
            try {
                m.setEnabled(false);
            } catch (RuntimeException ignored) {
                // already logged
            }
        }
    }
}
