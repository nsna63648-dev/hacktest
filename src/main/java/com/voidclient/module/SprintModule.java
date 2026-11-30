package com.voidclient.module;

import com.voidclient.core.Category;
import com.voidclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class SprintModule extends Module {
    private final BoolSetting hungerCheck = add(new BoolSetting("Hunger Check", true));

    public SprintModule() {
        super("Sprint", Category.MISC, "Automatically sprints while moving forward.");
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null || client.currentScreen != null) return;
        boolean forward = client.options.forwardKey.isPressed();
        if (!forward || p.isSneaking() || p.horizontalCollision) return;
        if (hungerCheck.get() && p.getHungerManager().getFoodLevel() <= 6) return;
        p.setSprinting(true);
    }
}
