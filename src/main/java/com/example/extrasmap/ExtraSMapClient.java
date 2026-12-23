package com.example.extrasmap;

import com.example.extrasmap.map.MapDataManager;
import com.example.extrasmap.render.MinimapHudRenderer;
import com.example.extrasmap.screen.FullscreenMapScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ExtraSMapClient implements ClientModInitializer {

    public static final String MOD_ID = "extrasmap";
    public static KeyBinding openMapKey;
    public static final MapDataManager MAP_MANAGER = new MapDataManager();

    @Override
    public void onInitializeClient() {
        openMapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.extrasmap.open_map",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.extrasmap"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            MAP_MANAGER.tick(client);

            while (openMapKey.wasPressed()) {
                client.setScreen(new FullscreenMapScreen(MAP_MANAGER));
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
                MinimapHudRenderer.render(drawContext, MAP_MANAGER));
    }
}
