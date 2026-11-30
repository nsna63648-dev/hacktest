package com.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    public final double min, max, step;

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name, def);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override public void set(Double v) {
        double d = Math.max(min, Math.min(max, v));
        if (step > 0) d = Math.round((d - min) / step) * step + min;
        value = Math.max(min, Math.min(max, d));
    }

    public int asInt() { return (int) Math.round(value); }
    public float asFloat() { return value.floatValue(); }
    public double fraction() { return (value - min) / (max - min); }

    public String display() {
        return step >= 1 ? Integer.toString(asInt()) : String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsDouble());
    }
}
