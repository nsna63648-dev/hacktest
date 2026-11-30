package com.voidclient;

import com.voidclient.config.ConfigManager;
import com.voidclient.hud.HudManager;
import com.voidclient.input.KeybindManager;
import com.voidclient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VoidClient implements ClientModInitializer {
    public static final String NAME = "VOID CLIENT";
    public static final Logger LOGGER = LoggerFactory.getLogger("voidclient");

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigManager.load();
        HudManager.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeybindManager.tick(client);
            ModuleManager.tick(client);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());

        LOGGER.info("{} loaded ({} modules)", NAME, ModuleManager.all().size());
    }
}
