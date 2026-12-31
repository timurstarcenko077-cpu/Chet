package dev.wrench.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class ModeSetting extends Setting<String> {
    private final String[] modes;

    public ModeSetting(String name, String def, String... modes) {
        super(name, def);
        this.modes = modes.clone();
        if (indexOf(def) < 0) throw new IllegalArgumentException(name + ": default not in modes");
    }

    private int indexOf(String m) {
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(m)) return i;
        return -1;
    }

    public boolean is(String m) { return value.equals(m); }

    public void cycle(int dir) {
        int i = indexOf(value);
        value = modes[Math.floorMod(i + dir, modes.length)];
    }

    @Override protected String sanitize(String v) { return indexOf(v) >= 0 ? v : value; }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement e) {
        String s = e.getAsString();
        if (indexOf(s) < 0) throw new IllegalArgumentException("unknown mode " + s);
        value = s;
    }
}
