package com.voidclient.input;

import com.voidclient.gui.VoidScreen;
import com.voidclient.module.ClientModule;
import com.voidclient.module.Module;
import com.voidclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/** Polls GLFW once per tick: opens the GUI and toggles modules bound to keys. */
public final class KeybindManager {
    private static final Set<Integer> DOWN = new HashSet<>();

    private KeybindManager() {}

    private static boolean pressedOnce(long window, int key) {
        if (key <= 0) return false;
        boolean now = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
        boolean was = DOWN.contains(key);
        if (now) DOWN.add(key); else DOWN.remove(key);
        return now && !was;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long window = mc.getWindow().getHandle();
        boolean idle = mc.currentScreen == null && mc.world != null && mc.player != null;

        boolean gui = pressedOnce(window, ClientModule.guiKeyCode());

        for (int i = 0; i < ModuleManager.all().size(); i++) {
            Module m = ModuleManager.all().get(i);
            if (pressedOnce(window, m.toggleKey.get()) && idle) m.toggle();
        }
        if (gui && idle) mc.setScreen(new VoidScreen());
    }

    /** Called when the GUI closes so a held key does not instantly re-trigger. */
    public static void clear() { DOWN.clear(); }
}
