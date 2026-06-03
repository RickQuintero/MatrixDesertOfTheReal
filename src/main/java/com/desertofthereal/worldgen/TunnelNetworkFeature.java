package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Secondary underground tunnel network (three horizontal cylinder tiers at Y=-25, 5, 30).
 *
 * Radii: 15-30 blocks (diameter 30-60) — wide enough for large hovercrafts.
 *
 * Aesthetics (per concept art):
 *   - NO blocking pillars in path
 *   - Machine cable strips running along walls at floor/ceiling level
 *   - Circuit board panels on wall face every 8 blocks
 *   - Red_machine_lantern accent lights on lower wall
 *   - Dim light nodes on ceiling
 *   - Concrete floor, concrete ceiling seal (prevents water leakage)
 */
public class TunnelNetworkFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING = 6;
    private static final int MIN_R   = 15;
    private static final int MAX_R   = 30;
    // Six horizontal tiers spread across the full min_y=-320 underground space
    private static final int[] LEVELS = {-260, -180, -100, -25, 5, 30};
    private static final int MAX_INF  = (MAX_R / 16) + 3;

    public TunnelNetworkFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int routeZ = chunkZ - MAX_INF; routeZ <= chunkZ + MAX_INF; routeZ++) {
            if (Math.floorMod(routeZ, SPACING) != 0) continue;
            int worldZCenter = routeZ * 16 + 8;
            for (int li = 0; li < LEVELS.length; li++) {
                carveEW(level, seed, chunkX, chunkZ, worldZCenter, LEVELS[li], radius(seed, routeZ, li));
            }
        }

        for (int routeX = chunkX - MAX_INF; routeX <= chunkX + MAX_INF; routeX++) {
            if (Math.floorMod(routeX, SPACING) != 0) continue;
            int worldXCenter = routeX * 16 + 8;
            for (int li = 0; li < LEVELS.length; li++) {
                carveNS(level, seed, chunkX, chunkZ, worldXCenter, LEVELS[li], radius(seed, routeX + 987654321L, li));
            }
        }

        return true;
    }

    // -----------------------------------------------------------------------

    private void carveEW(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldZCenter, int tunnelY, int radius) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 2;
        int maxY   = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableEW  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.X);

        for (int lz = 0; lz < 16; lz++) {
            int worldZ = startZ + lz;
            int dz     = worldZ - worldZCenter;
            if ((double) dz * dz >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dz * dz);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            boolean isWallBand = Math.abs(dz) >= radius - 3;
            boolean isOuterFace = Math.abs(dz) >= radius - 1;

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;

                // ── Carve interior (air) — also clears any water ──
                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                // Concrete floor
                level.setBlock(new BlockPos(worldX, yLow, worldZ), concrete, 2);
                // Concrete ceiling seal (prevents water draining in from above)
                level.setBlock(new BlockPos(worldX, yHigh, worldZ), concrete, 2);
                if (yHigh + 1 <= maxY) {
                    BlockState above = level.getBlockState(new BlockPos(worldX, yHigh + 1, worldZ));
                    if (!above.isAir()) level.setBlock(new BlockPos(worldX, yHigh + 1, worldZ), concrete, 2);
                }

                if (isWallBand) {
                    // Floor-level machine cable strip running along wall
                    level.setBlock(new BlockPos(worldX, yLow + 1, worldZ), cableEW, 2);
                    // Ceiling-level machine cable strip
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), cableEW, 2);

                    // Red lantern accent every 12 blocks on lower wall
                    if (worldX % 12 == 0 && isOuterFace) {
                        level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), lantern, 2);
                    }

                    // Circuit board panels on wall face every 8 blocks at mid-height
                    if (worldX % 8 == 0 && isOuterFace) {
                        int midY = (yLow + yHigh) / 2;
                        level.setBlock(new BlockPos(worldX, midY,     worldZ), circuitBlock(worldX, midY,     worldZ), 2);
                        level.setBlock(new BlockPos(worldX, midY + 1, worldZ), circuitBlock(worldX, midY + 1, worldZ), 2);
                    }
                }

                // Dim light on ceiling at tunnel centreline
                if (Math.abs(dz) < 3 && worldX % 16 == 8) {
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), dim, 2);
                }

                // Metal structural ring every 20 blocks (wall surface only — no path blocking)
                if (worldX % 20 == 0 && isOuterFace) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }
            }
        }
    }

    private void carveNS(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldXCenter, int tunnelY, int radius) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 2;
        int maxY   = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableNS  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z);

        for (int lx = 0; lx < 16; lx++) {
            int worldX = startX + lx;
            int dx     = worldX - worldXCenter;
            if ((double) dx * dx >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dx * dx);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            boolean isWallBand  = Math.abs(dx) >= radius - 3;
            boolean isOuterFace = Math.abs(dx) >= radius - 1;

            for (int lz = 0; lz < 16; lz++) {
                int worldZ = startZ + lz;

                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                level.setBlock(new BlockPos(worldX, yLow, worldZ), concrete, 2);
                level.setBlock(new BlockPos(worldX, yHigh, worldZ), concrete, 2);
                if (yHigh + 1 <= maxY) {
                    BlockState above = level.getBlockState(new BlockPos(worldX, yHigh + 1, worldZ));
                    if (!above.isAir()) level.setBlock(new BlockPos(worldX, yHigh + 1, worldZ), concrete, 2);
                }

                if (isWallBand) {
                    level.setBlock(new BlockPos(worldX, yLow + 1, worldZ), cableNS, 2);
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), cableNS, 2);

                    if (worldZ % 12 == 0 && isOuterFace) {
                        level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), lantern, 2);
                    }

                    if (worldZ % 8 == 0 && isOuterFace) {
                        int midY = (yLow + yHigh) / 2;
                        level.setBlock(new BlockPos(worldX, midY,     worldZ), circuitBlock(worldX, midY,     worldZ), 2);
                        level.setBlock(new BlockPos(worldX, midY + 1, worldZ), circuitBlock(worldX, midY + 1, worldZ), 2);
                    }
                }

                if (Math.abs(dx) < 3 && worldZ % 16 == 8) {
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), dim, 2);
                }

                if (worldZ % 20 == 0 && isOuterFace) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }
            }
        }
    }

    private static BlockState circuitBlock(int wx, int wy, int wz) {
        long h = ((long) wx * 6364136223846793005L) ^ ((long) wy * 1442695040888963407L)
               ^ ((long) wz * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L; h ^= h >>> 31;
        return switch ((int)(Math.abs(h) % 3)) {
            case 0  -> Registration.MACHINE_CIRCUIT_BOARD_0.get().defaultBlockState();
            case 1  -> Registration.MACHINE_CIRCUIT_BOARD_1.get().defaultBlockState();
            default -> Registration.MACHINE_CIRCUIT_BOARD_2.get().defaultBlockState();
        };
    }

    private static int radius(long worldSeed, long routeCoord, int level) {
        long h = worldSeed ^ (routeCoord * 6364136223846793005L + 1442695040888963407L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL;
        h ^= h >>> 31; h += level * 111111111L;
        return MIN_R + (int) (Math.abs(h) % (MAX_R - MIN_R + 1));
    }
}
