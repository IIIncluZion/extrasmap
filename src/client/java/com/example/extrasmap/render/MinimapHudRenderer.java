package com.example.extrasmap.render;

import com.example.extrasmap.map.MapDataManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;

public class MinimapHudRenderer {

    private static final int MAP_SIZE = 120;
    private static final int MARGIN = 10;

    public static void render(GuiGraphics graphics, MapDataManager manager) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.options.hideGui) return;

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int startX = screenWidth - MAP_SIZE - MARGIN;
        int startY = MARGIN;

        graphics.fill(startX - 2, startY - 2, startX + MAP_SIZE + 2, startY + MAP_SIZE + 2, 0xCC121212);
        graphics.fill(startX, startY, startX + MAP_SIZE, startY + MAP_SIZE, 0xFF1E1E1E);

        int playerX = (int) client.player.getX();
        int playerZ = (int) client.player.getZ();
        int halfSize = MAP_SIZE / 2;

        for (int dx = -halfSize; dx < halfSize; dx++) {
            for (int dz = -halfSize; dz < halfSize; dz++) {
                int worldX = playerX + dx;
                int worldZ = playerZ + dz;
                ChunkPos cPos = new ChunkPos(worldX >> 4, worldZ >> 4);

                int[] pixels = manager.getChunkColors().get(cPos);
                if (pixels != null) {
                    int color = pixels[(worldZ & 15) * 16 + (worldX & 15)];
                    if (manager.getForceloadedChunks().contains(cPos)) {
                        color = blendGreen(color);
                    }
                    graphics.fill(startX + halfSize + dx, startY + halfSize + dz,
                            startX + halfSize + dx + 1, startY + halfSize + dz + 1, color);
                }
            }
        }

        renderNearbyMobs(graphics, client, startX + halfSize, startY + halfSize, halfSize);
        graphics.fill(startX + halfSize - 2, startY + halfSize - 2, startX + halfSize + 2, startY + halfSize + 2, 0xFFFFFFFF);
        renderReadableWaypoints(graphics, client, manager, startX + halfSize, startY + halfSize, halfSize);
    }

    private static void renderNearbyMobs(GuiGraphics graphics, Minecraft client, int centerX, int centerY, int radius) {
        if (client.level == null || client.player == null) return;

        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity) || entity == client.player) continue;

            int dx = (int) (entity.getX() - client.player.getX());
            int dz = (int) (entity.getZ() - client.player.getZ());
            if (Math.abs(dx) >= radius - 4 || Math.abs(dz) >= radius - 4) continue;

            graphics.fill(centerX + dx - 2, centerY + dz - 2, centerX + dx + 2, centerY + dz + 2, 0xFFFF5555);
        }
    }

    private static void renderReadableWaypoints(GuiGraphics graphics, Minecraft client, MapDataManager manager, int centerX, int centerY, int radius) {
        Font font = client.font;
        for (MapDataManager.Waypoint wp : manager.getWaypoints()) {
            int dx = wp.x() - (int) client.player.getX();
            int dz = wp.z() - (int) client.player.getZ();

            int drawX = centerX + Math.max(-radius, Math.min(radius, dx));
            int drawY = centerY + Math.max(-radius, Math.min(radius, dz));

            int dist = (int) Math.hypot(dx, dz);
            String label = wp.name() + " (" + dist + "m)";
            int textWidth = font.width(label);

            graphics.fill(drawX - textWidth / 2 - 3, drawY - 12, drawX + textWidth / 2 + 3, drawY - 2, 0xD9101014);
            graphics.fill(drawX - textWidth / 2 - 3, drawY - 12, drawX - textWidth / 2 - 1, drawY - 2, wp.color());
            graphics.drawString(font, label, drawX - textWidth / 2, drawY - 11, 0xFFFFFFFF, true);
        }
    }

    private static int blendGreen(int color) {
        int r = ((color >> 16) & 0xFF) / 2;
        int g = Math.min(255, ((color >> 8) & 0xFF) / 2 + 128);
        int b = (color & 0xFF) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
