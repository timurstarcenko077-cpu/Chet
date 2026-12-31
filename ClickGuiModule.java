package dev.wrench.module.client;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.gui.ClickGui;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Not a normal toggle: its key opens the menu. The ClickGui itself closes on the same key. */
public final class ClickGuiModule extends Module {
    public ClickGuiModule() {
        super("ClickGUI", Category.CLIENT, GLFW.GLFW_KEY_RIGHT_SHIFT);
        hideFromList();
    }

    @Override
    public void toggle() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen instanceof ClickGui) return;
        mc.setScreen(new ClickGui());
    }

    @Override public boolean persistsEnabled() { return false; }

    /** The menu key can be changed but never cleared. */
    @Override public void setKey(int k) { if (k >= 0) super.setKey(k); }
}
