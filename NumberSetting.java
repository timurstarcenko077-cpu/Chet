package dev.wrench.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
    public final double min;
    public final double max;
    public final double step;

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name, snap(def, min, max, step));
        this.min = min;
        this.max = max;
        this.step = step;
    }

    static double snap(double v, double min, double max, double step) {
        if (!Double.isFinite(v)) v = min;
        v = Math.min(max, Math.max(min, v));
        if (step > 0) v = min + Math.round((v - min) / step) * step;
        v = Math.round(v * 1e6) / 1e6;
        return Math.min(max, Math.max(min, v));
    }

    @Override protected Double sanitize(Double v) { return snap(v, min, max, step); }

    public double d() { return value; }
    public float f() { return value.floatValue(); }
    public int i() { return (int) Math.round(value); }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement e) {
        double v = e.getAsDouble();
        if (!Double.isFinite(v)) throw new IllegalArgumentException("not finite");
        value = snap(v, min, max, step);
    }
}
