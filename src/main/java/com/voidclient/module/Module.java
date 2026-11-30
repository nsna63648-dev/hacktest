package com.voidclient.module;

import com.voidclient.VoidClient;
import com.voidclient.core.Category;
import com.voidclient.setting.KeybindSetting;
import com.voidclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Module {
    public final String name;
    public final String description;
    public final Category category;
    public final KeybindSetting toggleKey = new KeybindSetting("Toggle Key", -1);

    private boolean enabled;
    private final List<Setting<?>> settings = new ArrayList<>();

    public Module(String name, Category category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
        settings.add(toggleKey);
    }

    public <S extends Setting<?>> S add(S s) {
        settings.add(s);
        return s;
    }

    public List<Setting<?>> settings() { return Collections.unmodifiableList(settings); }

    public String id() { return category.name() + "/" + name; }

    public boolean isEnabled() { return enabled; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable(); else onDisable();
        } catch (Throwable t) {
            VoidClient.LOGGER.error("Module {} failed on {}", name, value ? "enable" : "disable", t);
        }
    }

    public void resetSettings() {
        for (Setting<?> s : settings) s.reset();
    }

    protected static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    // ---- hooks ----
    public void onEnable() {}
    public void onDisable() {}
    public void onTick(MinecraftClient client) {}
}
