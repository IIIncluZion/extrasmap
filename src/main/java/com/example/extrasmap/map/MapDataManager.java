package com.example.extrasmap.map;

import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MapDataManager {

    private final Map<ChunkPos, int[]> chunkColors = new ConcurrentHashMap<>();
    private final Set<ChunkPos> forceloadedChunks = ConcurrentHashMap.newKeySet();
    private final List<Waypoint> waypoints = Collections.synchronizedList(new ArrayList<>());

    private int scanTimer = 0;

    public record Waypoint(String name, int x, int y, int z, int color) {}

    public void tick(MinecraftClient client) {
        if (++scanTimer < 10) return;
        scanTimer = 0;

        World world = client.world;
        if (world == null || client.player == null) return;

        ChunkPos playerChunk = client.player.getChunkPos();
        int radius = 6;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos pos = new ChunkPos(playerChunk.x + dx, playerChunk.z + dz);
                if (world.isChunkLoaded(pos.x, pos.z)) {
                    scanChunk(world, pos);
                }
            }
        }
    }

    private void scanChunk(World world, ChunkPos pos) {
        WorldChunk chunk = world.getChunk(pos.x, pos.z);
        int[] pixels = new int[256];
        BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = pos.getStartX() + x;
                int worldZ = pos.getStartZ() + z;
                int topY = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z);

                mutablePos.set(worldX, topY, worldZ);
                BlockState state = chunk.getBlockState(mutablePos);
                while (state.isAir() && mutablePos.getY() > world.getBottomY()) {
                    mutablePos.move(0, -1, 0);
                    state = chunk.getBlockState(mutablePos);
                }

                int baseColor = state.getMapColor(world, mutablePos).getRenderColor(MapColor.Brightness.NORMAL);
                pixels[z * 16 + x] = applyHeightShading(baseColor, mutablePos.getY());
            }
        }
        chunkColors.put(pos, pixels);
    }

    private int applyHeightShading(int abgrColor, int y) {
        int r = abgrColor & 0xFF;
        int g = (abgrColor >> 8) & 0xFF;
        int b = (abgrColor >> 16) & 0xFF;

        float factor = Math.max(0.75f, Math.min(1.25f, 0.85f + (y - 64) * 0.003f));
        r = Math.min(255, (int) (r * factor));
        g = Math.min(255, (int) (g * factor));
        b = Math.min(255, (int) (b * factor));

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public void toggleChunkForceload(ChunkPos pos) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;

        if (forceloadedChunks.contains(pos)) {
            forceloadedChunks.remove(pos);
            client.player.networkHandler.sendChatCommand(
                    String.format(Locale.ROOT, "forceload remove %d %d", pos.getStartX(), pos.getStartZ())
            );
        } else {
            forceloadedChunks.add(pos);
            client.player.networkHandler.sendChatCommand(
                    String.format(Locale.ROOT, "forceload add %d %d", pos.getStartX(), pos.getStartZ())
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
