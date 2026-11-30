package com.voidclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.voidclient.VoidClient;
import com.voidclient.core.Category;
import com.voidclient.core.CategoryManager;
import com.voidclient.hud.HudManager;
import com.voidclient.module.Module;
import com.voidclient.module.ModuleManager;
import com.voidclient.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Saves/loads everything to config/voidclient.json. Never throws. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("voidclient.json"); }

    public static synchronized void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);

            JsonObject modules = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.isEnabled());
                JsonObject s = new JsonObject();
                for (Setting<?> st : m.settings()) s.add(st.name, st.save());
                o.add("settings", s);
                modules.add(m.id(), o);
            }
            root.add("modules", modules);

            JsonObject gui = new JsonObject();
            for (Category c : Category.values()) {
                var col = CategoryManager.column(c);
                if (!col.placed) continue;
                JsonObject o = new JsonObject();
                o.addProperty("x", col.x);
                o.addProperty("y", col.y);
                gui.add(c.name(), o);
            }
            root.add("gui", gui);
            root.add("hud", HudManager.save());

            Path f = file();
            Path tmp = f.resolveSibling("voidclient.json.tmp");
            Files.createDirectories(f.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(root, w);
            }
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable t) {
            VoidClient.LOGGER.error("Failed to save config", t);
        }
    }

    public static synchronized void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (BufferedReader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();

            JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : ModuleManager.all()) {
                if (!modules.has(m.id())) continue;
                try {
                    JsonObject o = modules.getAsJsonObject(m.id());
                    if (o.has("settings")) {
                        JsonObject s = o.getAsJsonObject("settings");
                        for (Setting<?> st : m.settings()) if (s.has(st.name)) st.load(s.get(st.name));
                    }
                    if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
                } catch (Throwable t) {
                    VoidClient.LOGGER.warn("Bad config entry for {}", m.id());
                }
            }

            if (root.has("gui")) {
                JsonObject gui = root.getAsJsonObject("gui");
                for (Category c : Category.values()) {
                    if (!gui.has(c.name())) continue;
                    JsonObject o = gui.getAsJsonObject(c.name());
                    var col = CategoryManager.column(c);
                    col.x = o.get("x").getAsInt();
                    col.y = o.get("y").getAsInt();
                    col.placed = true;
                }
            }
            if (root.has("hud")) HudManager.load(root.getAsJsonObject("hud"));
        } catch (Throwable t) {
            VoidClient.LOGGER.error("Failed to load config (using defaults)", t);
        }
    }
}
