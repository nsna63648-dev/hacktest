package com.voidclient.module;

import com.voidclient.VoidClient;
import com.voidclient.core.Category;
import com.voidclient.setting.BoolSetting;
import com.voidclient.setting.ModeSetting;
import com.voidclient.setting.NumberSetting;
import com.voidclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private static final List<Module> ALL = new ArrayList<>();
    private static final Map<Category, List<Module>> BY_CATEGORY = new EnumMap<>(Category.class);
    private static final Map<String, Module> BY_ID = new LinkedHashMap<>();
    private static boolean initialised;

    private ModuleManager() {}

    public static List<Module> all() { return Collections.unmodifiableList(ALL); }
    public static List<Module> of(Category c) { return BY_CATEGORY.getOrDefault(c, List.of()); }
    public static Module byId(String id) { return BY_ID.get(id); }

    public static void register(Module m) {
        ALL.add(m);
        BY_CATEGORY.computeIfAbsent(m.category, k -> new ArrayList<>()).add(m);
        BY_ID.put(m.id(), m);
    }

    /** Called every client tick. A module that throws is disabled instead of crashing the game. */
    public static void tick(MinecraftClient client) {
        for (int i = 0; i < ALL.size(); i++) {
            Module m = ALL.get(i);
            if (!m.isEnabled()) continue;
            try {
                m.onTick(client);
            } catch (Throwable t) {
                VoidClient.LOGGER.error("Module {} crashed in tick, disabling", m.name, t);
                m.setEnabled(false);
            }
        }
    }

    // ---- small helpers for the registry below ----
    private static NumberSetting num(String n, double d, double min, double max, double step) { return new NumberSetting(n, d, min, max, step); }
    private static BoolSetting bool(String n, boolean d) { return new BoolSetting(n, d); }
    private static ModeSetting mode(String n, String d, String... o) { return new ModeSetting(n, d, o); }

    /** Registers a module whose settings/GUI/config are complete; gameplay logic is added per-module later. */
    private static void stub(Category c, String name, String desc, Setting<?>... settings) {
        Module m = new Module(name, c, desc);
        for (Setting<?> s : settings) m.add(s);
        register(m);
    }

    public static void init() {
        if (initialised) return;
        initialised = true;

        Category C = Category.COMBAT, M = Category.MISC, D = Category.DONUT,
                E = Category.ENHANCING, R = Category.RENDER, L = Category.CLIENT, S = Category.SEARCH;

        // ---------------- COMBAT ----------------
        stub(C, "Aim Assist", "Smooth aiming assistance toward targets.", num("Range", 4.5, 1, 8, 0.1), num("Smoothness", 6, 1, 20, 0.5), num("FOV", 60, 10, 180, 5));
        stub(C, "Min Assist", "Light-touch aim correction.", num("Strength", 0.3, 0.05, 1, 0.05), num("Range", 4.0, 1, 8, 0.1));
        stub(C, "Motion Macro", "Replays a recorded movement sequence.", num("Speed", 1.0, 0.5, 2, 0.1), bool("Loop", false));
        stub(C, "Auto Double Click", "Sends a second click on attack.", num("Delay (ms)", 40, 0, 200, 5));
        stub(C, "Auto Crystal", "Crystal placement and attack helper.", num("Range", 4.5, 1, 6, 0.1), num("Delay (ms)", 50, 0, 500, 5));
        stub(C, "Auto Hit Crystal", "Hits crystals automatically.", num("Delay (ms)", 50, 0, 500, 5));
        stub(C, "Auto Mine Crystal", "Mines obsidian then places crystal.", num("Delay (ms)", 50, 0, 500, 5));
        stub(C, "Auto Jump Reset", "Resets jump for smoother knockback.", num("Chance %", 100, 0, 100, 5));
        register(new AutoTotemModule(C));
        stub(C, "Crystal Optimizer", "Removes crystal placement delay.", bool("Only Crystals", true));
        stub(C, "Bubble Miner", "Mining helper for bubble columns.", num("Delay (ms)", 100, 0, 500, 10));
        stub(C, "Elytra Swap", "Swaps chestplate and elytra.", mode("Mode", "Hotbar", "Hotbar", "Inventory"));
        stub(C, "Auto Hit", "Attacks when your cooldown is ready.", num("Cooldown %", 100, 50, 100, 5));
        stub(C, "Mace Helper", "Mace attack assistance.", num("Min Fall (blocks)", 3, 1, 20, 1));
        stub(C, "Shield Breaker", "Swaps to an axe against shields.", bool("Swap Back", true));
        stub(C, "Strict Hitboxes", "Only hits inside the exact hitbox.", num("Expand", 0.0, 0, 0.5, 0.05));
        stub(C, "Trigger Bot", "Attacks when crosshair is on a target.", num("Delay (ms)", 60, 0, 300, 5), bool("Players Only", true));
        stub(C, "Mace Reminder", "Reminds you when a mace attack is ready.", bool("Sound", true));

        // ---------------- MISC ----------------
        stub(M, "Auto Clicker", "Clicks while the button is held.", num("CPS", 10, 1, 20, 1), bool("Left Click", true), bool("Right Click", false));
        stub(M, "Auto Eat", "Eats when hunger is low.", num("Hunger Below", 14, 1, 19, 1));
        stub(M, "Auto Fish", "Reels in automatically.", num("Recast Delay (ms)", 800, 100, 3000, 50));
        stub(M, "Auto Inventory", "Sorts and equips armor.", num("Delay (ms)", 100, 0, 500, 10));
        stub(M, "Auto Loot", "Takes items from containers.", num("Delay (ms)", 50, 0, 500, 10));
        stub(M, "Auto Mine", "Holds attack on the targeted block.", bool("Auto Tool", true));
        register(new AutoJumpModule());
        register(new AutoTotemModule(M));
        stub(M, "Auto TP", "Teleport request helper.", bool("Auto Accept", false));
        stub(M, "Auto Tool", "Selects the best tool for a block.", bool("Swap Back", true));
        stub(M, "Auto Bow", "Releases the bow at full draw.", num("Draw (ticks)", 20, 3, 20, 1));
        stub(M, "Clean Snapper", "Screenshots without GUI elements.", bool("Hide HUD", true));
        stub(M, "Elytra Glide", "Glide assistance.", num("Pitch", 10, -30, 30, 1));
        stub(M, "Fast Place", "Removes the block placement delay.", num("Delay (ticks)", 0, 0, 4, 1));
        stub(M, "Freecam", "Detached camera.", num("Speed", 1.0, 0.1, 5, 0.1));
        stub(M, "Key Pearl", "Throws an ender pearl on keypress.", bool("Swap Back", true));
        stub(M, "Key Wind Charge", "Uses a wind charge on keypress.", bool("Swap Back", true));
        stub(M, "Mine Detect", "Detects mining activity nearby.", num("Range", 32, 8, 128, 8));
        register(new SprintModule());
        stub(M, "Spawn Protect", "Spawn protection helper.", bool("Notify", true));
        stub(M, "Auto Reconnect", "Reconnects after disconnect.", num("Delay (s)", 5, 1, 30, 1));

        // ---------------- DONUT ----------------
        stub(D, "Anti Trap", "Trap awareness helper.", bool("Notify", true));
        stub(D, "Rotation Sniper", "Rotation presets for quick aiming.", num("Speed", 5, 1, 20, 1));
        stub(D, "Auto Sell", "Sells items on a timer.", num("Delay (s)", 5, 1, 60, 1));
        stub(D, "Auto Spam Seller", "Repeats a sell message.", new com.voidclient.setting.TextSetting("Message", "/sell", 64), num("Delay (s)", 30, 5, 300, 5));
        stub(D, "Item Dropper", "Drops selected items.", num("Delay (ms)", 100, 0, 1000, 10));
        stub(D, "Netherite Finder", "Highlights netherite hotspots.", num("Range", 64, 8, 256, 8));
        stub(D, "Auto BTF Finder", "Base-finding automation.", num("Range", 64, 8, 256, 8));
        stub(D, "Auto Shulker Break", "Breaks placed shulkers.", bool("Collect", true));
        stub(D, "Tunnel Base Finder", "Scans tunnels for bases.", num("Range", 64, 8, 256, 8));
        stub(D, "Fire Starts", "Fire placement helper.", bool("Flint & Steel Only", true));
        stub(D, "Spawn Protect", "Spawn protection helper.", bool("Notify", true));
        stub(D, "Chunk Finder", "Finds unusual chunks.", num("Radius", 8, 1, 32, 1));
        stub(D, "SUS Chunk Finder", "Finds suspicious chunks.", num("Radius", 8, 1, 32, 1));

        // ---------------- ENHANCING ----------------
        stub(E, "Seed Chunk Finder", "Compares chunks against a world seed.", new com.voidclient.setting.TextSetting("Seed", "", 24), num("Radius", 8, 1, 32, 1));
        stub(E, "Hole ESP", "Shows safe holes.", new com.voidclient.setting.ColorSetting("Color", 0x34D399), num("Range", 12, 4, 32, 1));
        stub(E, "Light Finder", "Highlights low light levels.", num("Light Level", 7, 0, 15, 1));
        stub(E, "Suspicious ESP", "Highlights suspicious blocks.", new com.voidclient.setting.ColorSetting("Color", 0xF59E0B));

        // ---------------- RENDER ----------------
        stub(R, "Dim Sim", "Dimension and distance simulation.", num("Distance", 8, 2, 32, 1));
        register(new FullbrightModule());
        register(new HudModule());
        stub(R, "Player ESP", "Outlines players.", new com.voidclient.setting.ColorSetting("Color", 0xA78BFA), num("Line Width", 1.5, 0.5, 5, 0.1));
        stub(R, "Storage ESP", "Outlines storage blocks.", new com.voidclient.setting.ColorSetting("Color", 0xFBBF24), num("Line Width", 1.5, 0.5, 5, 0.1));
        stub(R, "Block ESP", "Outlines chosen blocks.", new com.voidclient.setting.ColorSetting("Color", 0x8B5CF6), num("Line Width", 1.5, 0.5, 5, 0.1), bool("Tracers", false));
        stub(R, "Target HUD", "Shows your current target.", bool("Show Health", true));
        stub(R, "Mobility HUD", "Shows speed and movement info.", bool("Show Speed", true));
        stub(R, "Free Look", "Look around without turning.", bool("Hold Key", true));

        // ---------------- CLIENT ----------------
        register(new ClientModule());
        stub(L, "Audio", "UI sound feedback.", num("Volume", 0.5, 0, 1, 0.05));
        stub(L, "Friends", "Friend list.", new com.voidclient.setting.TextSetting("Add Friend", "", 16));
        stub(L, "Discord Presence", "Rich Presence status.", new com.voidclient.setting.TextSetting("Status", "Playing VOID CLIENT", 48));

        // ---------------- SEARCH ----------------
        stub(S, "Finder", "General block finder.", new com.voidclient.setting.TextSetting("Block", "diamond_ore", 32), num("Range", 32, 8, 128, 8));
        stub(S, "Netherite Finder", "Searches for ancient debris.", num("Range", 64, 8, 256, 8));
        stub(S, "Hit First Finder", "Finds first-hit targets.", num("Range", 32, 8, 128, 8));
        stub(S, "Tunnel Base Finder", "Scans tunnels for bases.", num("Range", 64, 8, 256, 8));
        stub(S, "Chunk Finder", "Finds unusual chunks.", num("Radius", 8, 1, 32, 1));
        stub(S, "Chunk Finder with Nether Bracing Tunnel", "Chunk finder tuned for Nether tunnels.", num("Radius", 8, 1, 32, 1));
        stub(S, "SUS Chunk Finder", "Finds suspicious chunks.", num("Radius", 8, 1, 32, 1));
        stub(S, "Seed Chunk Finder", "Compares chunks against a world seed.", new com.voidclient.setting.TextSetting("Seed", "", 24));
        stub(S, "Light Finder", "Highlights low light levels.", num("Light Level", 7, 0, 15, 1));
    }
}
