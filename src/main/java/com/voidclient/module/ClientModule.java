package com.voidclient.module;

import com.voidclient.core.Category;
import com.voidclient.setting.BoolSetting;
import com.voidclient.setting.ColorSetting;
import com.voidclient.setting.KeybindSetting;
import com.voidclient.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

/** "Krypton": core client / GUI settings. Always applied, even when toggled off. */
public final class ClientModule extends Module {
    public static ClientModule INSTANCE;

    public final KeybindSetting guiKey = add(new KeybindSetting("GUI Key", GLFW.GLFW_KEY_RIGHT_SHIFT));
    public final ColorSetting accent = add(new ColorSetting("Accent Color", 0x8B5CF6));
    public final NumberSetting opacity = add(new NumberSetting("Panel Opacity", 0.85, 0.4, 1.0, 0.05));
    public final BoolSetting animations = add(new BoolSetting("Animations", true));
    public final BoolSetting customFont = add(new BoolSetting("Custom Font", true));

    public ClientModule() {
        super("Krypton", Category.CLIENT, "Core client and GUI settings.");
        INSTANCE = this;
        setEnabled(true);
    }

    public static int accentColor() { return INSTANCE == null ? 0xFF8B5CF6 : INSTANCE.accent.argb(); }
    public static int guiKeyCode() { return INSTANCE == null ? GLFW.GLFW_KEY_RIGHT_SHIFT : INSTANCE.guiKey.get(); }
    public static float opacityValue() { return INSTANCE == null ? 0.85f : INSTANCE.opacity.asFloat(); }
    public static boolean animationsOn() { return INSTANCE == null || INSTANCE.animations.get(); }
    public static boolean customFontOn() { return INSTANCE == null || INSTANCE.customFont.get(); }
}
