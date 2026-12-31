package dev.wrench.core.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
    public final String name;
    private final T defaultValue;
    protected T value;
    private BooleanSupplier visibility = () -> true;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public T get() { return value; }

    public void set(T v) {
        if (v != null) value = sanitize(v);
    }

    public void reset() { value = defaultValue; }

    protected T sanitize(T v) { return v; }

    /** The setting is shown in the GUI only while this returns true. */
    public Setting<T> visibleWhen(BooleanSupplier s) {
        this.visibility = s;
        return this;
    }

    public boolean isVisible() { return visibility.getAsBoolean(); }

    public abstract JsonElement toJson();

    /** Throws on malformed input; the caller skips that setting. */
    public abstract void fromJson(JsonElement e);
}
