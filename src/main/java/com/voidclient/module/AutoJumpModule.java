package com.voidclient.module;

import com.voidclient.core.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class AutoJumpModule extends Module {
    public AutoJumpModule() {
        super("Auto Jump", Category.MISC, "Jumps automatically when you walk into a block.");
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null || client.currentScreen != null) return;
        boolean moving = client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
                || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
        if (moving && p.isOnGround() && p.horizontalCollision && !p.isSneaking()) p.jump();
    }
}
