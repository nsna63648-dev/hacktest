package com.voidclient.module;

import com.voidclient.core.Category;
import com.voidclient.setting.BoolSetting;
import com.voidclient.setting.ColorSetting;
import com.voidclient.setting.ModeSetting;

public final class HudModule extends Module {
    public static HudModule INSTANCE;

    public final BoolSetting watermark = add(new BoolSetting("Watermark", true));
    public final BoolSetting fps = add(new BoolSetting("FPS", true));
    public final BoolSetting ping = add(new BoolSetting("Ping", true));
    public final BoolSetting coords = add(new BoolSetting("Coordinates", true));
    public final BoolSetting cps = add(new BoolSetting("CPS", true));
    public final BoolSetting playerInfo = add(new BoolSetting("Player Info", false));
    public final BoolSetting moduleList = add(new BoolSetting("Module List", true));
    public final BoolSetting background = add(new BoolSetting("Background", true));
    public final ModeSetting colorMode = add(new ModeSetting("Color Mode", "Accent", "Accent", "Custom", "White"));
    public final ColorSetting color = add(new ColorSetting("Custom Color", 0xA78BFA));

    public HudModule() {
        super("HUD", Category.RENDER, "On-screen info. Drag the panels while the GUI is open.");
        INSTANCE = this;
        setEnabled(true);
    }

    public int textColor() {
        if (colorMode.is("White")) return 0xFFFFFFFF;
        if (colorMode.is("Custom")) return color.argb();
        return ClientModule.accentColor();
    }
}
