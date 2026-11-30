package com.voidclient.module;

import com.voidclient.core.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

public final class FullbrightModule extends Module {
    private boolean applied;

    public FullbrightModule() {
        super("Fullbright", Category.RENDER, "Maximum brightness everywhere (client-side night vision).");
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (cur == null || cur.getDuration() < 220) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            applied = true;
        }
    }

    @Override
    public void onDisable() {
        ClientPlayerEntity p = mc().player;
        if (p != null && applied) p.removeStatusEffect(StatusEffects.NIGHT_VISION);
        applied = false;
    }
}
