package com.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Stores 0xRRGGBB. */
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int rgb) { super(name, rgb & 0xFFFFFF); }

    @Override public void set(Integer v) { value = v & 0xFFFFFF; }

    public int argb() { return 0xFF000000 | value; }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsInt());
    }
}
