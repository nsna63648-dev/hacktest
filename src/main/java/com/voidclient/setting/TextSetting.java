package com.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class TextSetting extends Setting<String> {
    public final int maxLength;

    public TextSetting(String name, String def, int maxLength) {
        super(name, def);
        this.maxLength = maxLength;
    }

    @Override public void set(String v) {
        value = v.length() > maxLength ? v.substring(0, maxLength) : v;
    }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) set(e.getAsString());
    }
}
