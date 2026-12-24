package com.example.extrasmap.map;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MapDataManager {

    private final Map<ChunkPos, int[]> chunkColors = new ConcurrentHashMap<>();
    private final Set<ChunkPos> forceloadedChunks = ConcurrentHashMap.newKeySet();
    private final List<Waypoint> waypoints = Collections.synchronizedList(new ArrayList<>());

    private int scanTimer = 0;

    public record Waypoint(String name, int x, int y, int z, int color) {}

    public void tick(Minecraft client) {
        if (++scanTimer < 10) return;
        scanTimer = 0;

        Level level = client.level;
        if (level == null || client.player == null) return;

        ChunkPos playerChunk = client.player.chunkPosition();
        int radius = 6;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos pos = new ChunkPos(playerChunk.x + dx, playerChunk.z + dz);
                if (level.hasChunk(pos.x, pos.z)) {
                    scanChunk(level, pos);
                }
            }
        }
    }

    private void scanChunk(Level level, ChunkPos pos) {
        LevelChunk chunk = level.getChunk(pos.x, pos.z);
        int[] pixels = new int[256];
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = pos.getMinBlockX() + x;
                int worldZ = pos.getMinBlockZ() + z;
                int topY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);

                mutablePos.set(worldX, topY, worldZ);
                BlockState state = chunk.getBlockState(mutablePos);
                while (state.isAir() && mutablePos.getY() > level.getMinY()) {
                    mutablePos.move(0, -1, 0);
                    state = chunk.getBlockState(mutablePos);
                }

                int baseColor = state.getMapColor(level, mutablePos).calculateARGB(MapColor.Brightness.NORMAL);
                pixels[z * 16 + x] = applyHeightShading(baseColor, mutablePos.getY());
            }
        }
        chunkColors.put(pos, pixels);
    }

    private int applyHeightShading(int argbColor, int y) {
        int r = (argbColor >> 16) & 0xFF;
        int g = (argbColor >> 8) & 0xFF;
        int b = argbColor & 0xFF;

        float factor = Math.max(0.75f, Math.min(1.25f, 0.85f + (y - 64) * 0.003f));
        r = Math.min(255, (int) (r * factor));
        g = Math.min(255, (int) (g * factor));
        b = Math.min(255, (int) (b * factor));

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public void toggleChunkForceload(ChunkPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.connection == null) return;

        if (forceloadedChunks.contains(pos)) {
            forceloadedChunks.remove(pos);
            client.player.connection.sendCommand(
                    String.format(Locale.ROOT, "forceload remove %d %d", pos.getMinBlockX(), pos.getMinBlockZ())
            );
        } else {
            forceloadedChunks.add(pos);
            client.player.connection.sendCommand(
                    String.format(Locale.ROOT, "forceload add %d %d", pos.getMinBlockX(), pos.getMinBlockZ())
            );
        }
    }

    public Map<ChunkPos, int[]> getChunkColors() {
        return chunkColors;
    }

    public Set<ChunkPos> getForceloadedChunks() {
        return forceloadedChunks;
    }

    public List<Waypoint> getWaypoints() {
        return waypoints;
    }
}
