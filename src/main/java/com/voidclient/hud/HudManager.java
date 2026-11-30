package com.voidclient.hud;

import com.google.gson.JsonObject;
import com.voidclient.gui.Render;
import com.voidclient.module.ClientModule;
import com.voidclient.module.HudModule;
import com.voidclient.module.Module;
import com.voidclient.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Draws the HUD panels. Panels can be dragged while the VOID GUI is open. */
public final class HudManager {
    public static final class Panel {
        public final String id;
        public int x, y, w = 60, h = 12;
        public boolean placed;

        Panel(String id) { this.id = id; }

        public boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public static final Panel INFO = new Panel("info");
    public static final Panel MODULES = new Panel("modules");

    private static final ArrayDeque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    private static final List<Module> SORTED = new ArrayList<>();
    private static final List<String> LINES = new ArrayList<>();

    private HudManager() {}

    @SuppressWarnings("deprecation")
    public static void init() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            try {
                render(ctx);
            } catch (Throwable t) {
                com.voidclient.VoidClient.LOGGER.error("HUD render failed", t);
            }
        });
    }

    public static Panel hit(double mx, double my) {
        if (MODULES.contains(mx, my)) return MODULES;
        if (INFO.contains(mx, my)) return INFO;
        return null;
    }

    public static JsonObject save() {
        JsonObject o = new JsonObject();
        for (Panel p : new Panel[]{INFO, MODULES}) {
            if (!p.placed) continue;
            JsonObject po = new JsonObject();
            po.addProperty("x", p.x);
            po.addProperty("y", p.y);
            o.add(p.id, po);
        }
        return o;
    }

    public static void load(JsonObject o) {
        for (Panel p : new Panel[]{INFO, MODULES}) {
            if (!o.has(p.id)) continue;
            JsonObject po = o.getAsJsonObject(p.id);
            p.x = po.get("x").getAsInt();
            p.y = po.get("y").getAsInt();
            p.placed = true;
        }
    }

    // ---- CPS sampling (per frame, so fast clicks are not missed) ----
    private static void sampleClicks(long window) {
        long now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftDown) LEFT_CLICKS.addLast(now);
        if (r && !rightDown) RIGHT_CLICKS.addLast(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000) LEFT_CLICKS.pollFirst();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000) RIGHT_CLICKS.pollFirst();
    }

    private static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        HudModule hud = HudModule.INSTANCE;
        if (hud == null || !hud.isEnabled() || mc.player == null || mc.world == null) return;
        if (mc.options.hudHidden) return;
        if (mc.getWindow() == null) return;

        sampleClicks(mc.getWindow().getHandle());

        float savedAlpha = Render.alpha;
        Render.alpha = 1f;
        int sw = mc.getWindow().getScaledWidth();
        int color = hud.textColor();
        boolean bg = hud.background.get();

        // ---- info panel ----
        LINES.clear();
        if (hud.watermark.get()) LINES.add("VOID CLIENT");
        if (hud.fps.get()) LINES.add("FPS  " + mc.getCurrentFps());
        if (hud.ping.get()) LINES.add("Ping  " + ping(mc) + " ms");
        if (hud.coords.get()) {
            ClientPlayerEntity p = mc.player;
            LINES.add(String.format(java.util.Locale.ROOT, "XYZ  %.1f  %.1f  %.1f", p.getX(), p.getY(), p.getZ()));
        }
        if (hud.cps.get()) LINES.add("CPS  " + LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size());
        if (hud.playerInfo.get()) {
            ClientPlayerEntity p = mc.player;
            LINES.add(String.format(java.util.Locale.ROOT, "HP %.1f  Food %d  Armor %d",
                    p.getHealth(), p.getHungerManager().getFoodLevel(), p.getArmor()));
        }

        if (!INFO.placed) { INFO.x = 4; INFO.y = 4; INFO.placed = true; }
        int lh = Render.FONT_H + 3;
        int maxW = 40;
        for (String s : LINES) maxW = Math.max(maxW, Render.width(s));
        INFO.w = maxW + 10;
        INFO.h = Math.max(lh, LINES.size() * lh);
        clamp(INFO, mc);
        for (int i = 0; i < LINES.size(); i++) {
            int y = INFO.y + i * lh;
            if (bg) Render.rect(ctx, INFO.x, y, INFO.w, lh, 0x99101014);
            Render.rect(ctx, INFO.x, y, 2, lh, ClientModule.accentColor());
            Render.text(ctx, LINES.get(i), INFO.x + 6, y + 2, i == 0 && hud.watermark.get() ? Render.WHITE : color);
        }

        // ---- module list ----
        if (hud.moduleList.get()) {
            SORTED.clear();
            for (Module m : ModuleManager.all()) if (m.isEnabled() && m != hud && !(m instanceof ClientModule)) SORTED.add(m);
            SORTED.sort(Comparator.comparingInt((Module m) -> Render.width(m.name)).reversed());

            int mw = 40;
            for (Module m : SORTED) mw = Math.max(mw, Render.width(m.name));
            MODULES.w = mw + 10;
            MODULES.h = Math.max(lh, SORTED.size() * lh);
            if (!MODULES.placed) { MODULES.x = sw - MODULES.w - 4; MODULES.y = 4; MODULES.placed = true; }
            clamp(MODULES, mc);
            for (int i = 0; i < SORTED.size(); i++) {
                Module m = SORTED.get(i);
                int y = MODULES.y + i * lh;
                if (bg) Render.rect(ctx, MODULES.x, y, MODULES.w, lh, 0x99101014);
                Render.rect(ctx, MODULES.x + MODULES.w - 2, y, 2, lh, ClientModule.accentColor());
                Render.textRight(ctx, m.name, MODULES.x + MODULES.w - 6, y + 2, color);
            }
        } else {
            MODULES.w = 0;
            MODULES.h = 0;
        }
        Render.alpha = savedAlpha;
    }

    private static void clamp(Panel p, MinecraftClient mc) {
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        p.x = Math.max(0, Math.min(sw - Math.max(p.w, 10), p.x));
        p.y = Math.max(0, Math.min(sh - Math.max(p.h, 10), p.y));
    }

    private static int ping(MinecraftClient mc) {
        if (mc.getNetworkHandler() == null || mc.player == null) return 0;
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }
}
