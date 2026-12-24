package com.example.extrasmap.screen;

import com.example.extrasmap.map.MapDataManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;

import java.util.Map;

public class FullscreenMapScreen extends Screen {

    private final MapDataManager manager;
    private double centerX;
    private double centerZ;
    private int zoom = 2;

    public FullscreenMapScreen(MapDataManager manager) {
        super(Component.literal("ExtraSMap"));
        this.manager = manager;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            this.centerX = client.player.getX();
            this.centerZ = client.player.getZ();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xEE0D0F12);

        int halfW = this.width / 2;
        int halfH = this.height / 2;

        for (Map.Entry<ChunkPos, int[]> entry : manager.getChunkColors().entrySet()) {
            ChunkPos cPos = entry.getKey();
            int[] pixels = entry.getValue();

            int chunkScreenX = halfW + (int) ((cPos.getMinBlockX() - centerX) * zoom);
            int chunkScreenZ = halfH + (int) ((cPos.getMinBlockZ() - centerZ) * zoom);
            int chunkPixelSize = 16 * zoom;

            if (chunkScreenX + chunkPixelSize < 0 || chunkScreenX > this.width ||
                    chunkScreenZ + chunkPixelSize < 0 || chunkScreenZ > this.height) {
                continue;
            }

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int px = chunkScreenX + x * zoom;
                    int pz = chunkScreenZ + z * zoom;
                    graphics.fill(px, pz, px + zoom, pz + zoom, pixels[z * 16 + x]);
                }
            }

            if (manager.getForceloadedChunks().contains(cPos)) {
                graphics.fill(chunkScreenX, chunkScreenZ, chunkScreenX + chunkPixelSize, chunkScreenZ + chunkPixelSize, 0x4400FF66);
                graphics.renderOutline(chunkScreenX, chunkScreenZ, chunkPixelSize, chunkPixelSize, 0xFF00FF66);
            }
        }

        int hoveredWorldX = (int) Math.floor(centerX + (mouseX - halfW) / (double) zoom);
        int hoveredWorldZ = (int) Math.floor(centerZ + (mouseY - halfH) / (double) zoom);
        ChunkPos hoveredChunk = new ChunkPos(hoveredWorldX >> 4, hoveredWorldZ >> 4);

        int hoverScreenX = halfW + (int) ((hoveredChunk.getMinBlockX() - centerX) * zoom);
        int hoverScreenZ = halfH + (int) ((hoveredChunk.getMinBlockZ() - centerZ) * zoom);
        graphics.renderOutline(hoverScreenX, hoverScreenZ, 16 * zoom, 16 * zoom, 0xAAFFFFFF);

        String hint = String.format("Чанк [%d, %d] | ПКМ: прогрузка | СКМ: метка | Колесо: зум",
                hoveredChunk.x, hoveredChunk.z);
        graphics.drawCenteredString(this.font, hint, halfW, this.height - 18, 0xFFCCCCCC);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int halfW = this.width / 2;
        int halfH = this.height / 2;
        int worldX = (int) Math.floor(centerX + (mouseX - halfW) / (double) zoom);
        int worldZ = (int) Math.floor(centerZ + (mouseY - halfH) / (double) zoom);

        if (button == 1) {
            manager.toggleChunkForceload(new ChunkPos(worldX >> 4, worldZ >> 4));
            return true;
        }
        if (button == 2) {
            manager.getWaypoints().add(new MapDataManager.Waypoint(
                    "Метка #" + (manager.getWaypoints().size() + 1), worldX, 70, worldZ, 0xFF00D2FF
            ));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            centerX -= dragX / zoom;
            centerZ -= dragY / zoom;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY > 0 && zoom < 8) zoom++;
        else if (scrollY < 0 && zoom > 1) zoom--;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
