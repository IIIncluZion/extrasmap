package com.example.extrasmap;

import com.example.extrasmap.map.MapDataManager;
import com.example.extrasmap.render.MinimapHudRenderer;
import com.example.extrasmap.screen.FullscreenMapScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class ExtraSMapClient implements ClientModInitializer {

    public static final String MOD_ID = "extrasmap";
    public static KeyMapping openMapKey;
    public static final MapDataManager MAP_MANAGER = new MapDataManager();

    @Override
    public void onInitializeClient() {
        openMapKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.extrasmap.open_map",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.extrasmap"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            MAP_MANAGER.tick(client);

            while (openMapKey.consumeClick()) {
                client.setScreen(new FullscreenMapScreen(MAP_MANAGER));
            }
        });

        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) ->
                MinimapHudRenderer.render(guiGraphics, MAP_MANAGER));
    }
}
