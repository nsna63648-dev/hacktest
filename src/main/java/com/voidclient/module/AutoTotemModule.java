package com.voidclient.module;

import com.voidclient.core.Category;
import com.voidclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoTotemModule extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
    private final NumberSetting health = add(new NumberSetting("Health Below (0 = always)", 0, 0, 20, 1));
    private int cooldown;

    public AutoTotemModule(Category category) {
        super("Auto Totem", category, "Keeps a Totem of Undying in your offhand.");
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null || client.interactionManager == null || client.currentScreen != null) return;
        if (cooldown > 0) { cooldown--; return; }
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (health.asInt() > 0 && p.getHealth() > health.asInt()) return;

        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                int slot = i < 9 ? 36 + i : i; // player screen handler slot ids
                client.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                cooldown = delay.asInt();
                return;
            }
        }
    }
}
