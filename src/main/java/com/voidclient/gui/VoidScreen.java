package com.voidclient.gui;

import com.voidclient.config.ConfigManager;
import com.voidclient.core.Category;
import com.voidclient.core.CategoryManager;
import com.voidclient.hud.HudManager;
import com.voidclient.module.ClientModule;
import com.voidclient.module.Module;
import com.voidclient.module.ModuleManager;
import com.voidclient.setting.BoolSetting;
import com.voidclient.setting.ColorSetting;
import com.voidclient.setting.KeybindSetting;
import com.voidclient.setting.ModeSetting;
import com.voidclient.setting.NumberSetting;
import com.voidclient.setting.Setting;
import com.voidclient.setting.TextSetting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * VOID CLIENT main GUI: one draggable column per category, plus a settings panel per module.
 * LMB on the dot = toggle, LMB on the name = open settings, RMB = toggle.
 */
public class VoidScreen extends Screen {
    private static final int HEADER_H = 18;
    private static final int ROW_H = 15;
    private static final int GAP = 6;

    // settings panel
    private static final int PW = 232;
    private static final int P_HEAD = 26;
    private static final int P_FOOT = 22;

    private float progress = 0f;
    private boolean closing;
    private long lastNanos = System.nanoTime();

    private final Map<Module, Float> hover = new IdentityHashMap<>();

    // drag state
    private Category dragCat;
    private int dragOffX, dragOffY;
    private HudManager.Panel dragPanel;

    // settings state
    private Module current;
    private float sScroll;
    private Setting<?> expanded;
    private final float[] hsb = new float[3];
    private NumberSetting dragSlider;
    private int dragSliderX, dragSliderW;
    private ColorSetting dragColor;
    private int dragColorBar, dragColorX, dragColorW;
    private KeybindSetting listening;
    private TextSetting focusedText;

    public VoidScreen() {
        super(Text.literal("VOID CLIENT"));
    }

    @Override public boolean shouldPause() { return false; }

    // =====================================================================
    // Layout helpers
    // =====================================================================
    private int colW() {
        int n = Category.values().length;
        int w = (this.width - 24 - (n - 1) * GAP) / n;
        return Math.max(72, Math.min(96, w));
    }

    private void placeColumns() {
        int cw = colW();
        int n = Category.values().length;
        int total = n * cw + (n - 1) * GAP;
        int startX = (this.width - total) / 2;
        int i = 0;
        for (Category c : Category.values()) {
            CategoryManager.Column col = CategoryManager.column(c);
            if (!col.placed) {
                col.x = startX + i * (cw + GAP);
                col.y = 24;
                col.placed = true;
            }
            col.x = Math.max(0, Math.min(this.width - cw, col.x));
            col.y = Math.max(0, Math.min(this.height - HEADER_H - 4, col.y));
            i++;
        }
    }

    private int bodyH(Category c, CategoryManager.Column col) {
        int content = ModuleManager.of(c).size() * ROW_H;
        int avail = this.height - 8 - (col.y + HEADER_H);
        return Math.max(ROW_H, Math.min(content, avail));
    }

    private void clampScroll(Category c, CategoryManager.Column col) {
        int content = ModuleManager.of(c).size() * ROW_H;
        float max = Math.max(0, content - bodyH(c, col));
        col.scroll = Math.max(0, Math.min(max, col.scroll));
    }

    // =====================================================================
    // Rendering
    // =====================================================================
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // no vanilla blur: keep the game visible behind the UI
        Render.alpha = easeOut(progress);
        Render.rect(ctx, 0, 0, this.width, this.height, 0x55000000);
    }

    private static float easeOut(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;

        if (ClientModule.animationsOn()) {
            progress += (closing ? -1 : 1) * dt / 0.16f;
        } else {
            progress = closing ? 0 : 1;
        }
        progress = Math.max(0, Math.min(1, progress));
        if (closing && progress <= 0f) {
            finishClose();
            return;
        }

        float eased = easeOut(progress);
        Render.alpha = eased;
        int yOff = (int) ((1 - eased) * 10);

        renderBackground(ctx, mouseX, mouseY, delta);
        placeColumns();

        boolean settingsOpen = current != null;
        float colAlpha = settingsOpen ? 0.35f : 1f;

        // HUD panel outlines (draggable hint)
        for (HudManager.Panel p : new HudManager.Panel[]{HudManager.INFO, HudManager.MODULES}) {
            if (p.w > 0 && p.h > 0) {
                Render.outline(ctx, p.x - 1, p.y - 1, p.w + 2, p.h + 2, Render.withAlpha(ClientModule.accentColor(), 0.55f));
            }
        }

        Render.alpha = eased * colAlpha;
        for (Category c : Category.values()) drawColumn(ctx, c, mouseX, mouseY, dt, yOff, !settingsOpen);

        Render.alpha = eased;
        if (settingsOpen) drawSettings(ctx, mouseX, mouseY, yOff);

        Render.alpha = 1f;
    }

    private void drawColumn(DrawContext ctx, Category cat, int mx, int my, float dt, int yOff, boolean interactive) {
        CategoryManager.Column col = CategoryManager.column(cat);
        int cw = colW();
        int x = col.x, y = col.y + yOff;
        int accent = ClientModule.accentColor();
        List<Module> mods = ModuleManager.of(cat);
        int bh = bodyH(cat, col);
        clampScroll(cat, col);

        // header
        Render.rect(ctx, x, y, cw, HEADER_H, Render.BG_HEADER);
        Render.rect(ctx, x, y + HEADER_H - 1, cw, 1, Render.withAlpha(accent, 0.9f));
        Render.text(ctx, cat.label, x + 8, y + (HEADER_H - Render.FONT_H) / 2, Render.WHITE);
        Render.textRight(ctx, Integer.toString(mods.size()), x + cw - 6, y + (HEADER_H - Render.FONT_H) / 2, Render.DARK_GRAY);

        // body
        int by = y + HEADER_H;
        int panel = Render.withAlpha(Render.BG_PANEL, ClientModule.opacityValue() / 0.85f);
        Render.rect(ctx, x, by, cw, bh, panel);

        ctx.enableScissor(x, by, x + cw, by + bh);
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int ry = by + i * ROW_H - (int) col.scroll;
            if (ry + ROW_H < by || ry > by + bh) continue;

            boolean over = interactive && mx >= x && mx < x + cw && my >= ry && my < ry + ROW_H
                    && my >= by && my < by + bh;
            float h = hover.getOrDefault(m, 0f);
            h += ((over ? 1f : 0f) - h) * Math.min(1f, dt * 14f);
            hover.put(m, h);

            if (h > 0.01f) Render.rect(ctx, x, ry, cw, ROW_H, Render.withAlpha(Render.BG_ROW_HOV, h));
            boolean on = m.isEnabled();
            if (on) Render.rect(ctx, x, ry, 2, ROW_H, accent);

            Render.dot(ctx, x + 7, ry + (ROW_H - 5) / 2, on ? accent : Render.DARK_GRAY);
            int nameCol = on ? Render.WHITE : Render.lerp(Render.GRAY, Render.WHITE, h);
            String name = Render.fit(m.name, cw - 24 - (m.toggleKey.isBound() ? 22 : 0));
            Render.text(ctx, name, x + 17, ry + (ROW_H - Render.FONT_H) / 2, nameCol);
            if (m.toggleKey.isBound()) {
                Render.textRight(ctx, m.toggleKey.keyName(), x + cw - 5, ry + (ROW_H - Render.FONT_H) / 2, Render.DARK_GRAY);
            }
        }
        ctx.disableScissor();

        // scrollbar
        int content = mods.size() * ROW_H;
        if (content > bh) {
            int sbH = Math.max(10, bh * bh / content);
            int sbY = by + (int) ((bh - sbH) * (col.scroll / (content - bh)));
            Render.rect(ctx, x + cw - 2, sbY, 1, sbH, Render.withAlpha(accent, 0.6f));
        }
    }

    // ---- settings panel -------------------------------------------------
    private static final class Row {
        final Setting<?> s;
        final int y, h;
        Row(Setting<?> s, int y, int h) { this.s = s; this.y = y; this.h = h; }
    }

    private int rowHeight(Setting<?> s) {
        if (s instanceof NumberSetting) return 24;
        if (s instanceof ModeSetting ms) return 18 + (expanded == s ? ms.options.length * 13 + 2 : 0);
        if (s instanceof ColorSetting) return 18 + (expanded == s ? 52 : 0);
        return 18;
    }

    private List<Row> buildRows() {
        List<Row> rows = new ArrayList<>();
        int y = 0;
        for (Setting<?> s : current.settings()) {
            int h = rowHeight(s);
            rows.add(new Row(s, y, h));
            y += h;
        }
        return rows;
    }

    private int contentH(List<Row> rows) {
        return rows.isEmpty() ? 0 : rows.get(rows.size() - 1).y + rows.get(rows.size() - 1).h;
    }

    private int panelH(List<Row> rows) {
        return Math.min(this.height - 24, P_HEAD + contentH(rows) + 6 + P_FOOT);
    }

    private void drawSettings(DrawContext ctx, int mx, int my, int yOff) {
        List<Row> rows = buildRows();
        int ph = panelH(rows);
        int px = (this.width - PW) / 2;
        int py = (this.height - ph) / 2 + yOff;
        int accent = ClientModule.accentColor();

        Render.rect(ctx, px, py, PW, ph, 0xF2101014);
        Render.rect(ctx, px, py, PW, P_HEAD, Render.BG_HEADER);
        Render.rect(ctx, px, py + P_HEAD - 1, PW, 1, Render.withAlpha(accent, 0.9f));
        Render.outline(ctx, px, py, PW, ph, Render.LINE);

        Render.text(ctx, current.name, px + 10, py + 4, Render.WHITE);
        Render.text(ctx, Render.fit(current.description, PW - 70), px + 10, py + 14, Render.GRAY);

        // enabled pill
        int pillX = px + PW - 34, pillY = py + 8;
        boolean on = current.isEnabled();
        Render.rrect(ctx, pillX, pillY, 24, 10, on ? Render.withAlpha(accent, 0.45f) : Render.BG_FIELD);
        Render.rect(ctx, on ? pillX + 14 : pillX + 2, pillY + 2, 8, 6, on ? accent : Render.DARK_GRAY);

        int areaTop = py + P_HEAD + 3;
        int areaH = ph - P_HEAD - P_FOOT - 6;
        int content = contentH(rows);
        sScroll = Math.max(0, Math.min(Math.max(0, content - areaH), sScroll));

        ctx.enableScissor(px, areaTop, px + PW, areaTop + areaH);
        for (Row r : rows) {
            int ry = areaTop + r.y - (int) sScroll;
            if (ry + r.h < areaTop || ry > areaTop + areaH) continue;
            drawRow(ctx, r, px, ry, mx, my, accent);
        }
        ctx.disableScissor();

        // footer buttons
        int fy = py + ph - P_FOOT + 4;
        button(ctx, "Back", px + 8, fy, 52, 14, mx, my, false);
        button(ctx, "Reset", px + PW / 2 - 26, fy, 52, 14, mx, my, false);
        button(ctx, "Save", px + PW - 60, fy, 52, 14, mx, my, true);
    }

    private void button(DrawContext ctx, String label, int x, int y, int w, int h, int mx, int my, boolean primary) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        int base = primary ? Render.withAlpha(ClientModule.accentColor(), 0.55f) : Render.BG_FIELD;
        int col = over ? Render.lerp(base, 0xFFFFFFFF, 0.12f) : base;
        Render.rrect(ctx, x, y, w, h, col);
        Render.textCenter(ctx, label, x + w / 2, y + (h - Render.FONT_H) / 2 + 1, Render.WHITE);
    }

    private void drawRow(DrawContext ctx, Row r, int px, int ry, int mx, int my, int accent) {
        Setting<?> s = r.s;
        int left = px + 10, right = px + PW - 10;
        int ty = ry + 5;
        Render.text(ctx, s.name, left, ty, Render.GRAY);

        if (s instanceof BoolSetting b) {
            Render.rrect(ctx, right - 12, ry + 3, 12, 12, Render.BG_FIELD);
            Render.outline(ctx, right - 12, ry + 3, 12, 12, Render.LINE);
            if (b.get()) Render.rect(ctx, right - 9, ry + 6, 6, 6, accent);
        } else if (s instanceof NumberSetting n) {
            Render.textRight(ctx, n.display(), right, ty, Render.WHITE);
            int by = ry + 17;
            Render.rect(ctx, left, by, right - left, 3, Render.BG_FIELD);
            int fw = (int) ((right - left) * n.fraction());
            Render.rect(ctx, left, by, fw, 3, accent);
            Render.rect(ctx, left + fw - 1, by - 2, 3, 7, Render.WHITE);
        } else if (s instanceof ModeSetting m) {
            int bw = 84;
            Render.rrect(ctx, right - bw, ry + 2, bw, 14, Render.BG_FIELD);
            Render.text(ctx, Render.fit(m.get(), bw - 16), right - bw + 5, ry + 5, Render.WHITE);
            Render.textRight(ctx, expanded == s ? "^" : "v", right - 4, ry + 5, Render.GRAY);
            if (expanded == s) {
                int oy = ry + 19;
                for (String o : m.options) {
                    boolean sel = o.equals(m.get());
                    boolean over = mx >= right - bw && mx < right && my >= oy && my < oy + 13;
                    if (over) Render.rect(ctx, right - bw, oy, bw, 13, Render.BG_ROW_HOV);
                    Render.text(ctx, o, right - bw + 5, oy + 2, sel ? accent : Render.WHITE);
                    oy += 13;
                }
            }
        } else if (s instanceof ColorSetting c) {
            Render.rrect(ctx, right - 22, ry + 4, 22, 10, c.argb());
            Render.outline(ctx, right - 22, ry + 4, 22, 10, Render.LINE);
            if (expanded == s) {
                int bw = right - left;
                for (int bar = 0; bar < 3; bar++) {
                    int by = ry + 20 + bar * 16;
                    for (int i = 0; i < bw; i += 2) {
                        float f = i / (float) bw;
                        int rgb = switch (bar) {
                            case 0 -> Color.HSBtoRGB(f, 1f, 1f);
                            case 1 -> Color.HSBtoRGB(hsb[0], f, hsb[2]);
                            default -> Color.HSBtoRGB(hsb[0], hsb[1], f);
                        };
                        Render.rect(ctx, left + i, by, 2, 9, 0xFF000000 | (rgb & 0xFFFFFF));
                    }
                    int kx = left + (int) (hsb[bar] * bw);
                    Render.rect(ctx, kx - 1, by - 2, 3, 13, Render.WHITE);
                }
            }
        } else if (s instanceof KeybindSetting k) {
            int bw = 72;
            Render.rrect(ctx, right - bw, ry + 2, bw, 14, Render.BG_FIELD);
            boolean lis = listening == k;
            Render.textCenter(ctx, lis ? "press a key..." : k.keyName(), right - bw / 2, ry + 5, lis ? accent : Render.WHITE);
        } else if (s instanceof TextSetting t) {
            int bw = 110;
            Render.rrect(ctx, right - bw, ry + 2, bw, 14, Render.BG_FIELD);
            boolean foc = focusedText == t;
            if (foc) Render.outline(ctx, right - bw, ry + 2, bw, 14, Render.withAlpha(accent, 0.8f));
            String shown = t.get() + (foc && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            while (shown.length() > 1 && Render.width(shown) > bw - 8) shown = shown.substring(1);
            Render.text(ctx, shown, right - bw + 4, ry + 5, Render.WHITE);
        }
    }

    // =====================================================================
    // Input
    // =====================================================================
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        if (closing) return true;

        if (current != null) return clickSettings((int) mx, (int) my, btn);

        // columns
        int cw = colW();
        for (Category cat : Category.values()) {
            CategoryManager.Column col = CategoryManager.column(cat);
            if (mx < col.x || mx >= col.x + cw) continue;
            if (my >= col.y && my < col.y + HEADER_H) {
                if (btn == 0) {
                    dragCat = cat;
                    dragOffX = (int) mx - col.x;
                    dragOffY = (int) my - col.y;
                }
                return true;
            }
            int by = col.y + HEADER_H, bh = bodyH(cat, col);
            if (my >= by && my < by + bh) {
                int idx = (int) ((my - by + col.scroll) / ROW_H);
                List<Module> mods = ModuleManager.of(cat);
                if (idx >= 0 && idx < mods.size()) {
                    Module m = mods.get(idx);
                    if (btn == 1) m.toggle();
                    else if (btn == 0) {
                        if (mx < col.x + 16) m.toggle();
                        else openSettings(m);
                    }
                }
                return true;
            }
        }

        // HUD panels
        HudManager.Panel p = HudManager.hit(mx, my);
        if (p != null && btn == 0) {
            dragPanel = p;
            dragOffX = (int) mx - p.x;
            dragOffY = (int) my - p.y;
            return true;
        }
        return true;
    }

    private void openSettings(Module m) {
        current = m;
        sScroll = 0;
        expanded = null;
        listening = null;
        focusedText = null;
    }

    private void backToList() {
        current = null;
        expanded = null;
        listening = null;
        focusedText = null;
        dragSlider = null;
        dragColor = null;
        ConfigManager.save();
    }

    private boolean clickSettings(int mx, int my, int btn) {
        List<Row> rows = buildRows();
        int ph = panelH(rows);
        int px = (this.width - PW) / 2;
        int py = (this.height - ph) / 2;
        int left = px + 10, right = px + PW - 10;

        // outside panel -> back
        if (mx < px || mx >= px + PW || my < py || my >= py + ph) {
            backToList();
            return true;
        }

        // enabled pill
        if (mx >= px + PW - 34 && mx < px + PW - 10 && my >= py + 8 && my < py + 18) {
            current.toggle();
            return true;
        }

        // footer
        int fy = py + ph - P_FOOT + 4;
        if (my >= fy && my < fy + 14) {
            if (mx >= px + 8 && mx < px + 60) { backToList(); return true; }
            if (mx >= px + PW / 2 - 26 && mx < px + PW / 2 + 26) { current.resetSettings(); expanded = null; return true; }
            if (mx >= px + PW - 60 && mx < px + PW - 8) { ConfigManager.save(); return true; }
        }

        int areaTop = py + P_HEAD + 3;
        int areaH = ph - P_HEAD - P_FOOT - 6;
        if (my < areaTop || my >= areaTop + areaH) return true;

        listening = null;
        for (Row r : rows) {
            int ry = areaTop + r.y - (int) sScroll;
            if (my < ry || my >= ry + r.h) continue;
            Setting<?> s = r.s;
            int rel = my - ry;

            if (!(s instanceof TextSetting)) focusedText = null;

            if (s instanceof BoolSetting b) {
                b.toggle();
            } else if (s instanceof NumberSetting n) {
                if (rel >= 10) {
                    dragSlider = n;
                    dragSliderX = left;
                    dragSliderW = right - left;
                    applySlider(mx);
                }
            } else if (s instanceof ModeSetting m) {
                if (rel < 18) {
                    expanded = expanded == s ? null : s;
                } else if (rel >= 19) {
                    int idx = (rel - 19) / 13;
                    if (idx >= 0 && idx < m.options.length) m.set(m.options[idx]);
                    expanded = null;
                }
            } else if (s instanceof ColorSetting c) {
                if (rel < 18) {
                    if (expanded == s) expanded = null;
                    else {
                        expanded = s;
                        Color.RGBtoHSB((c.get() >> 16) & 255, (c.get() >> 8) & 255, c.get() & 255, hsb);
                    }
                } else {
                    int bar = (rel - 18) / 16;
                    if (bar >= 0 && bar < 3) {
                        dragColor = c;
                        dragColorBar = bar;
                        dragColorX = left;
                        dragColorW = right - left;
                        applyColor(mx);
                    }
                }
            } else if (s instanceof KeybindSetting k) {
                listening = k;
            } else if (s instanceof TextSetting t) {
                focusedText = t;
            }
            return true;
        }
        focusedText = null;
        return true;
    }

    private void applySlider(int mx) {
        if (dragSlider == null) return;
        double f = Math.max(0, Math.min(1, (mx - dragSliderX) / (double) dragSliderW));
        dragSlider.set(dragSlider.min + f * (dragSlider.max - dragSlider.min));
    }

    private void applyColor(int mx) {
        if (dragColor == null) return;
        float f = Math.max(0f, Math.min(1f, (mx - dragColorX) / (float) dragColorW));
        hsb[dragColorBar] = f;
        dragColor.set(Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        int mx = (int) click.x(), my = (int) click.y();
        if (dragSlider != null) { applySlider(mx); return true; }
        if (dragColor != null) { applyColor(mx); return true; }
        if (dragCat != null) {
            CategoryManager.Column col = CategoryManager.column(dragCat);
            col.x = mx - dragOffX;
            col.y = my - dragOffY;
            return true;
        }
        if (dragPanel != null) {
            dragPanel.x = mx - dragOffX;
            dragPanel.y = my - dragOffY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        boolean was = dragCat != null || dragPanel != null || dragSlider != null || dragColor != null;
        dragCat = null;
        dragPanel = null;
        dragSlider = null;
        dragColor = null;
        if (was) ConfigManager.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (current != null) {
            sScroll -= (float) (vertical * 14);
            return true;
        }
        int cw = colW();
        for (Category cat : Category.values()) {
            CategoryManager.Column col = CategoryManager.column(cat);
            if (mx >= col.x && mx < col.x + cw && my >= col.y && my < col.y + HEADER_H + bodyH(cat, col)) {
                col.scroll -= (float) (vertical * ROW_H * 2);
                clampScroll(cat, col);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();

        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { /* cancel */ }
            else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) listening.set(-1);
            else listening.set(key);
            listening = null;
            return true;
        }

        if (focusedText != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                String v = focusedText.get();
                if (!v.isEmpty()) focusedText.set(v.substring(0, v.length() - 1));
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                focusedText = null;
            }
            return true;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (current != null) backToList(); else requestClose();
            return true;
        }
        if (key == ClientModule.guiKeyCode()) {
            requestClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (focusedText != null) {
            int cp = input.codepoint();
            if (cp >= 32 && cp != 127) focusedText.set(focusedText.get() + new String(Character.toChars(cp)));
            return true;
        }
        return false;
    }

    // =====================================================================
    // Closing (animated)
    // =====================================================================
    private void requestClose() {
        if (!ClientModule.animationsOn()) { finishClose(); return; }
        closing = true;
    }

    @Override
    public void close() { requestClose(); }

    private void finishClose() {
        ConfigManager.save();
        Render.alpha = 1f;
        if (this.client != null) this.client.setScreen(null);
    }

    @Override
    public void removed() {
        Render.alpha = 1f;
        hover.clear();
    }
}
