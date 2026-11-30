package com.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting<String> {
    public final String[] options;

    public ModeSetting(String name, String def, String... options) {
        super(name, def);
        this.options = options;
    }

    public boolean is(String s) { return value.equalsIgnoreCase(s); }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return;
        String s = e.getAsString();
        for (String o : options) if (o.equals(s)) { value = o; return; }
    }
}
