package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Zion-style underground tunnel network. Three horizontal cylinder networks
 * at Y= -25, 5, 30 — all safely below the surface (top of largest tunnel at 30+20=50).
 * Grid spacing: every 6 chunks (96 blocks).
 * Walls: ruined_concrete floor, ruined_metal support beams every 8 blocks.
 * No surface lighting — tunnels are dark by design.
 */
public class TunnelNetworkFeature extends Feature<NoneFeatureConfiguration> {

    private static final int   SPACING  = 6;
    private static final int   MIN_R    = 10;
    private static final int   MAX_R    = 20;
    private static final int[] LEVELS   = {-25, 5, 30};
    private static final int   MAX_INF  = (MAX_R / 16) + 2;

    public TunnelNetworkFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int routeZ = chunkZ - MAX_INF; routeZ <= chunkZ + MAX_INF; routeZ++) {
            if (Math.floorMod(routeZ, SPACING) != 0) continue;
            int worldZCenter = routeZ * 16 + 8;
            for (int li = 0; li < LEVELS.length; li++) {
                carveEW(level, chunkX, chunkZ, worldZCenter, LEVELS[li], radius(seed, routeZ, li));
            }
        }

        for (int routeX = chunkX - MAX_INF; routeX <= chunkX + MAX_INF; routeX++) {
            if (Math.floorMod(routeX, SPACING) != 0) continue;
            int worldXCenter = routeX * 16 + 8;
            for (int li = 0; li < LEVELS.length; li++) {
                carveNS(level, chunkX, chunkZ, worldXCenter, LEVELS[li], radius(seed, routeX + 987654321L, li));
            }
        }

        return true;
    }

    private void carveEW(WorldGenLevel level, int chunkX, int chunkZ,
            int worldZCenter, int tunnelY, int radius) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 2;
        int maxY   = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();

        for (int lz = 0; lz < 16; lz++) {
            int worldZ = startZ + lz;
            int dz     = worldZ - worldZCenter;
            if ((double) dz * dz >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dz * dz);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;

                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                level.setBlock(new BlockPos(worldX, yLow, worldZ), concrete, 2);

                // Support beams: metal pillars near tunnel centre every 8 world-X blocks
                if (worldX % 8 == 4 && Math.abs(dz) < 2) {
                    level.setBlock(new BlockPos(worldX, yLow + 1, worldZ), metal, 2);
                    level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), metal, 2);
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), metal, 2);
                }
            }
        }
    }

    private void carveNS(WorldGenLevel level, int chunkX, int chunkZ,
            int worldXCenter, int tunnelY, int radius) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 2;
        int maxY   = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int worldX = startX + lx;
            int dx     = worldX - worldXCenter;
            if ((double) dx * dx >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dx * dx);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            for (int lz = 0; lz < 16; lz++) {
                int worldZ = startZ + lz;

                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                level.setBlock(new BlockPos(worldX, yLow, worldZ), concrete, 2);

                if (worldZ % 8 == 4 && Math.abs(dx) < 2) {
                    level.setBlock(new BlockPos(worldX, yLow + 1, worldZ), metal, 2);
                    level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), metal, 2);
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), metal, 2);
                }
            }
        }
    }

    private static int radius(long worldSeed, long routeCoord, int level) {
        long h = worldSeed ^ (routeCoord * 6364136223846793005L + 1442695040888963407L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL;
        h ^= h >>> 31; h += level * 111111111L;
        return MIN_R + (int) (Math.abs(h) % (MAX_R - MIN_R + 1));
    }
}
