package dev.wrench.core;

import dev.wrench.core.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    public final String name;
    public final Category category;

    private final List<Setting<?>> settings = new ArrayList<>();
    private final int defaultKey;
    private int key;
    private boolean enabled;
    private boolean defaultEnabled;
    private boolean hidden;

    protected Module(String name, Category category, int defaultKey) {
        this.name = name;
        this.category = category;
        this.defaultKey = defaultKey;
        this.key = defaultKey;
    }

    protected <S extends Setting<?>> S add(S s) {
        settings.add(s);
        return s;
    }

    /** Keep the module out of the on-screen module list. */
    protected final void hideFromList() { hidden = true; }

    /** Module starts enabled and returns to enabled on "reset all". */
    protected final void enableByDefault() {
        defaultEnabled = true;
        enabled = true;
    }

    public boolean isHidden() { return hidden; }
    public List<Setting<?>> getSettings() { return Collections.unmodifiableList(settings); }
    public boolean isEnabled() { return enabled; }
    public int getKey() { return key; }
    public void setKey(int k) { key = k < GLFW.GLFW_KEY_UNKNOWN || k > GLFW.GLFW_KEY_LAST ? GLFW.GLFW_KEY_UNKNOWN : k; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean v) {
        if (v == enabled) return;
        enabled = v;
        if (v) onEnable(); else onDisable();
    }

    /** False for modules whose on/off state is not part of a saved profile. */
    public boolean persistsEnabled() { return true; }

    /** Small grey text after the name in the module list, or null. */
    public String suffix() { return null; }

    public void resetToDefaults() {
        setEnabled(defaultEnabled);
        for (Setting<?> s : settings) s.reset();
        key = defaultKey;
    }

    protected void onEnable() {}
    protected void onDisable() {}

    /** Start of the client tick, before the player ticks and sends movement packets. */
    public void onPreTick(MinecraftClient mc) {}

    /** End of the client tick. */
    public void onTick(MinecraftClient mc) {}

    public void onHud(DrawContext ctx, MinecraftClient mc) {}
}
