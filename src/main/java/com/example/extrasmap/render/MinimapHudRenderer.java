package com.example.extrasmap.render;

import com.example.extrasmap.map.MapDataManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;

public class MinimapHudRenderer {

    private static final int MAP_SIZE = 120;
    private static final int MARGIN = 10;

    public static void render(DrawContext context, MapDataManager manager) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        int screenWidth = client.getWindow().getScaledWidth();
        int startX = screenWidth - MAP_SIZE - MARGIN;
        int startY = MARGIN;

        context.fill(startX - 2, startY - 2, startX + MAP_SIZE + 2, startY + MAP_SIZE + 2, 0xCC121212);
        context.fill(startX, startY, startX + MAP_SIZE, startY + MAP_SIZE, 0xFF1E1E1E);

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
                    context.fill(startX + halfSize + dx, startY + halfSize + dz,
                            startX + halfSize + dx + 1, startY + halfSize + dz + 1, color);
                }
            }
        }

        renderNearbyMobs(context, client, startX + halfSize, startY + halfSize, halfSize);
        context.fill(startX + halfSize - 2, startY + halfSize - 2, startX + halfSize + 2, startY + halfSize + 2, 0xFFFFFFFF);
        renderReadableWaypoints(context, client, manager, startX + halfSize, startY + halfSize, halfSize);
    }

    @SuppressWarnings("unchecked")
    private static void renderNearbyMobs(DrawContext context, MinecraftClient client, int centerX, int centerY, int radius) {
        if (client.world == null || client.player == null) return;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity) || entity == client.player) continue;

            int dx = (int) (entity.getX() - client.player.getX());
            int dz = (int) (entity.getZ() - client.player.getZ());
            if (Math.abs(dx) >= radius - 4 || Math.abs(dz) >= radius - 4) continue;

            try {
                EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) client.getEntityRenderDispatcher().getRenderer(entity);
                Identifier texture = renderer.getTexture(entity);
                context.drawTexture(texture, centerX + dx - 3, centerY + dz - 3, 6, 6, 8f, 8f, 8, 8, 64, 64);
            } catch (Exception ignored) {
                context.fill(centerX + dx - 1, centerY + dz - 1, centerX + dx + 2, centerY + dz + 2, 0xFFFF5555);
            }
        }
    }

    private static void renderReadableWaypoints(DrawContext context, MinecraftClient client, MapDataManager manager, int centerX, int centerY, int radius) {
        TextRenderer font = client.textRenderer;
        for (MapDataManager.Waypoint wp : manager.getWaypoints()) {
            int dx = wp.x() - (int) client.player.getX();
            int dz = wp.z() - (int) client.player.getZ();

            int drawX = centerX + Math.max(-radius, Math.min(radius, dx));
            int drawY = centerY + Math.max(-radius, Math.min(radius, dz));

            int dist = (int) Math.hypot(dx, dz);
            String label = wp.name() + " (" + dist + "m)";
            int textWidth = font.getWidth(label);

            context.fill(drawX - textWidth / 2 - 3, drawY - 12, drawX + textWidth / 2 + 3, drawY - 2, 0xD9101014);
            context.fill(drawX - textWidth / 2 - 3, drawY - 12, drawX - textWidth / 2 - 1, drawY - 2, wp.color());
            context.drawTextWithShadow(font, label, drawX - textWidth / 2, drawY - 11, 0xFFFFFFFF);
        }
    }

    private static int blendGreen(int color) {
        int r = ((color >> 16) & 0xFF) / 2;
        int g = Math.min(255, ((color >> 8) & 0xFF) / 2 + 128);
        int b = (color & 0xFF) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
