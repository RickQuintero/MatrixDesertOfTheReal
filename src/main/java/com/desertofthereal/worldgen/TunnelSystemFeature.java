package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Primary underground transport network. Three tunnel scales all at Y = 0:
 *
 *   MICRO  — every  4 chunks, radius 12  (diameter ~24)
 *   MAIN   — every  8 chunks, radius 18  (diameter ~36)
 *   ARTERY — every 16 chunks, radius 30  (diameter ~60)
 *
 * Machine tunnel aesthetics (per concept art):
 *   - CLEAR PATH: no pillars, columns, or blocking decorations in the walkable area
 *   - Machine cables run continuously along floor/ceiling edges and upper walls
 *   - Circuit board panels integrated into wall face at regular intervals
 *   - Red_machine_lantern accent lighting + dim_light ceiling nodes
 *   - Concrete floor + concrete ceiling seal (prevents waterfalls)
 *   - Wall-face structural metal ribs (at outermost wall surface only)
 *
 * Junctions: carved LAST so intersection spheres always override any
 * floor/ceiling blocks laid by the cylinder pass — guarantees clear crossings.
 * ARTERY×ARTERY junctions get a 15-block-radius vertical shaft to the surface.
 */
public class TunnelSystemFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MICRO_SP  = 4;   private static final int MICRO_R  = 12;
    private static final int MAIN_SP   = 8;   private static final int MAIN_R   = 18;
    private static final int ARTERY_SP = 16;  private static final int ARTERY_R = 30;
    private static final int TUNNEL_Y  =    0;  // upper arterial network
    private static final int DEEP_Y    = -110;  // mid-deep network
    private static final int DEEPER_Y  = -220;  // deepest network (min_y=-320 gives full room)
    private static final int MAX_INF   = (ARTERY_R / 16) + 4;

    public TunnelSystemFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // ── Tier 1: upper arterial network at Y = 0 ──
        processScale(level, seed,           chunkX, chunkZ, MICRO_SP,  MICRO_R,  false, TUNNEL_Y);
        processScale(level, seed,           chunkX, chunkZ, MAIN_SP,   MAIN_R,   true,  TUNNEL_Y);
        processScale(level, seed,           chunkX, chunkZ, ARTERY_SP, ARTERY_R, true,  TUNNEL_Y);

        // ── Tier 2: mid-deep network at Y = -110 ──
        processScale(level, seed + 111111L, chunkX, chunkZ, MICRO_SP,  MICRO_R,  false, DEEP_Y);
        processScale(level, seed + 111111L, chunkX, chunkZ, MAIN_SP,   MAIN_R,   true,  DEEP_Y);
        processScale(level, seed + 111111L, chunkX, chunkZ, ARTERY_SP, ARTERY_R, true,  DEEP_Y);

        // ── Tier 3: deepest network at Y = -220 (new space from min_y=-320) ──
        processScale(level, seed + 222222L, chunkX, chunkZ, MAIN_SP,   MAIN_R,   true,  DEEPER_Y);
        processScale(level, seed + 222222L, chunkX, chunkZ, ARTERY_SP, ARTERY_R, true,  DEEPER_Y);

        // Junctions carved LAST — ARTERY×ARTERY crossings get 15-radius access shafts
        // that span from minY (-320) to surface, connecting all three tunnel tiers.
        carveJunctions(level, chunkX, chunkZ);

        return true;
    }

    // -----------------------------------------------------------------------
    // Cylindrical tunnel carving
    // -----------------------------------------------------------------------

    private void processScale(WorldGenLevel level, long seed,
            int chunkX, int chunkZ, int spacing, int radius, boolean decorate, int tunnelY) {
        int inf = (radius / 16) + 2;

        for (int routeZ = chunkZ - inf; routeZ <= chunkZ + inf; routeZ++) {
            if (Math.floorMod(routeZ, spacing) != 0) continue;
            carveEW(level, seed, chunkX, chunkZ, routeZ * 16 + 8, tunnelY, radius, decorate);
        }
        for (int routeX = chunkX - inf; routeX <= chunkX + inf; routeX++) {
            if (Math.floorMod(routeX, spacing) != 0) continue;
            carveNS(level, seed, chunkX, chunkZ, routeX * 16 + 8, tunnelY, radius, decorate);
        }
    }

    private void carveEW(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldZCenter, int tunnelY, int radius, boolean decorate) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState floor    = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableEW  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.X);

        for (int lz = 0; lz < 16; lz++) {
            int worldZ = startZ + lz;
            int dz = worldZ - worldZCenter;
            if ((double) dz * dz >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dz * dz);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            boolean isWallBand  = Math.abs(dz) >= radius - 3;
            boolean isOuterFace = Math.abs(dz) >= radius - 1;

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;

                // ── Core carve — air + floor + waterproof ceiling seal ──
                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                level.setBlock(new BlockPos(worldX, yLow, worldZ), floor, 2);
                level.setBlock(new BlockPos(worldX, yHigh, worldZ), floor, 2);
                if (yHigh + 1 <= maxY && !level.getBlockState(new BlockPos(worldX, yHigh + 1, worldZ)).isAir()) {
                    level.setBlock(new BlockPos(worldX, yHigh + 1, worldZ), floor, 2);
                }

                if (!decorate) continue;

                // ── Machine cables on wall band ──
                if (isWallBand) {
                    // Continuous cable strips at floor and ceiling edges
                    level.setBlock(new BlockPos(worldX, yLow  + 1, worldZ), cableEW, 2);
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), cableEW, 2);

                    // Additional cable at upper-mid wall (running parallel)
                    if (isOuterFace) {
                        int upperMid = tunnelY + (int)(halfH * 0.65);
                        if (upperMid < yHigh && upperMid > yLow) {
                            level.setBlock(new BlockPos(worldX, upperMid, worldZ), cableEW, 2);
                        }
                    }
                }

                // ── Structural metal rib on outer face every 20 blocks (wall only, never path) ──
                if (worldX % 20 == 0 && isOuterFace) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }

                // ── Circuit board panels on outer wall face every 8 blocks ──
                if (worldX % 8 == 2 && isOuterFace) {
                    int midY = (yLow + yHigh) / 2;
                    for (int dy = -1; dy <= 2; dy++) {
                        int py = midY + dy;
                        if (py > yLow && py < yHigh) {
                            level.setBlock(new BlockPos(worldX, py, worldZ), circuitBlock(worldX, py, worldZ), 2);
                        }
                    }
                }

                // ── Red lantern accent at lower wall every 16 blocks ──
                if (worldX % 16 == 8 && isOuterFace) {
                    level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), lantern, 2);
                }

                // ── Dim light on ceiling centreline every 16 blocks ──
                if (Math.abs(dz) < 4 && worldX % 16 == 4) {
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), dim, 2);
                }
            }
        }
    }

    private void carveNS(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldXCenter, int tunnelY, int radius, boolean decorate) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState floor    = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableNS  = Registration.MACHINE_CABLE.get().defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z);

        for (int lx = 0; lx < 16; lx++) {
            int worldX = startX + lx;
            int dx = worldX - worldXCenter;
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
                level.setBlock(new BlockPos(worldX, yLow, worldZ), floor, 2);
                level.setBlock(new BlockPos(worldX, yHigh, worldZ), floor, 2);
                if (yHigh + 1 <= maxY && !level.getBlockState(new BlockPos(worldX, yHigh + 1, worldZ)).isAir()) {
                    level.setBlock(new BlockPos(worldX, yHigh + 1, worldZ), floor, 2);
                }

                if (!decorate) continue;

                if (isWallBand) {
                    level.setBlock(new BlockPos(worldX, yLow  + 1, worldZ), cableNS, 2);
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), cableNS, 2);
                    if (isOuterFace) {
                        int upperMid = tunnelY + (int)(halfH * 0.65);
                        if (upperMid < yHigh && upperMid > yLow) {
                            level.setBlock(new BlockPos(worldX, upperMid, worldZ), cableNS, 2);
                        }
                    }
                }

                if (worldZ % 20 == 0 && isOuterFace) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }

                if (worldZ % 8 == 2 && isOuterFace) {
                    int midY = (yLow + yHigh) / 2;
                    for (int dy = -1; dy <= 2; dy++) {
                        int py = midY + dy;
                        if (py > yLow && py < yHigh) {
                            level.setBlock(new BlockPos(worldX, py, worldZ), circuitBlock(worldX, py, worldZ), 2);
                        }
                    }
                }

                if (worldZ % 16 == 8 && isOuterFace) {
                    level.setBlock(new BlockPos(worldX, yLow + 2, worldZ), lantern, 2);
                }

                if (Math.abs(dx) < 4 && worldZ % 16 == 4) {
                    level.setBlock(new BlockPos(worldX, yHigh - 1, worldZ), dim, 2);
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Junction spheres — carved AFTER cylinders so they always clear crossings
    // -----------------------------------------------------------------------

    private void carveJunctions(WorldGenLevel level, int chunkX, int chunkZ) {
        int inf = MAX_INF + 2;

        for (int ez = chunkZ - inf; ez <= chunkZ + inf; ez++) {
            int r1 = junctionRadius(ez, true);
            if (r1 == 0) continue;
            int jz = ez * 16 + 8;

            for (int ex = chunkX - inf; ex <= chunkX + inf; ex++) {
                int r2 = junctionRadius(ex, false);
                if (r2 == 0) continue;
                int jx = ex * 16 + 8;

                int bigR = Math.max(r1, r2);
                if (bigR < MAIN_R) continue;

                // Sphere radius = 35 % larger than the biggest tunnel
                int jRadius = (int)(bigR * 1.35) + 3;

                // ── STEP 1: Build the access shaft FIRST so its concrete walls exist ──
                // The spheres (step 2) carve AFTER the shaft, so they always win and
                // the shaft concrete never overwrites the junction chamber air.
                if (r1 == ARTERY_R && r2 == ARTERY_R) {
                    carveAccessShaft(level, chunkX, chunkZ, jx, jz, 15);
                }

                // ── STEP 2: Carve junction spheres at all three tier depths ──
                // These run AFTER the shaft and override shaft walls with clean air.
                carveSphere(level, chunkX, chunkZ, jx, TUNNEL_Y,  jz, jRadius);
                carveSphere(level, chunkX, chunkZ, jx, DEEP_Y,    jz, jRadius);
                carveSphere(level, chunkX, chunkZ, jx, DEEPER_Y,  jz, jRadius);

                // Intermediate connecting spheres — smooth the shaft between tier chambers
                int midY1 = (TUNNEL_Y + DEEP_Y)   / 2;
                int midY2 = (DEEP_Y   + DEEPER_Y) / 2;
                int connectR = jRadius / 2 + 4;
                carveSphere(level, chunkX, chunkZ, jx, midY1, jz, connectR);
                carveSphere(level, chunkX, chunkZ, jx, midY2, jz, connectR);
            }
        }
    }

    private static int junctionRadius(int routeIdx, boolean ewAxis) {
        if (Math.floorMod(routeIdx, ARTERY_SP) == 0) return ARTERY_R;
        if (Math.floorMod(routeIdx, MAIN_SP)   == 0) return MAIN_R;
        return 0;
    }

    private static void carveSphere(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wyc, int wzc, int radius) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dxdx = (double)(wx - wxc) * (wx - wxc);
            if (dxdx > sqR) continue;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dzdz = (double)(wz - wzc) * (wz - wzc);
                double horiz2 = dxdx + dzdz;
                if (horiz2 > sqR) continue;

                double halfH = Math.sqrt(sqR - horiz2);
                int yLow  = Math.max((int) Math.ceil(wyc  - halfH), minY);
                int yHigh = Math.min((int) Math.floor(wyc + halfH), maxY);

                for (int y = yLow; y <= yHigh; y++) {
                    level.setBlock(new BlockPos(wx, y, wz), air, 2);
                }
            }
        }
    }

    /**
     * Wide vertical access shaft from deep underground to surface.
     * radius=15 gives diameter=30 — suitable for large hovercrafts.
     * Concrete walls with machine cable, metal bands, circuit boards.
     */
    private static void carveAccessShaft(WorldGenLevel level,
            int chunkX, int chunkZ, int wxc, int wzc, int shaftR) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 3;
        int maxY   = level.getMaxBuildHeight() - 2;

        int sx    = Math.max(startX, Math.min(startX + 15, wxc));
        int sz    = Math.max(startZ, Math.min(startZ + 15, wzc));
        int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);

        double sqO = (double) shaftR * shaftR;
        double sqI = (double)(shaftR - 3) * (shaftR - 3);

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState cableY   = Registration.MACHINE_CABLE.get().defaultBlockState();
        BlockState circuit0 = Registration.MACHINE_CIRCUIT_BOARD_0.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqO) continue;

                boolean isWall = h2 > sqI;
                boolean isOuterFace = h2 > sqO * 0.85;
                int topY = Math.min(surfY + 4, maxY);

                for (int y = minY; y <= topY; y++) {
                    if (isWall) {
                        int relY = y - minY;
                        if (relY % 20 == 0)                        level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        else if (isOuterFace && relY % 10 == 5)    level.setBlock(new BlockPos(wx, y, wz), circuit0, 2);
                        else                                        level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    } else {
                        // Core is fully open — no cable column
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }

                // Dim lights on the rim every 10 blocks of height
                if (isOuterFace) {
                    for (int y = TUNNEL_Y; y <= Math.min(surfY, maxY); y += 10) {
                        level.setBlock(new BlockPos(wx, y, wz), (y % 20 == 0) ? lantern : dim, 2);
                    }
                }

                // ── Junction sphere at TUNNEL_Y (carved last) ──
                // Radius = shaftR + 8 = 23, wider than the shaft so it clears the
                // shaft walls at the connection, creating a smooth open chamber.
                int jSR = shaftR + 8;
                double sqJSR = (double) jSR * jSR;
                for (int y = Math.max(TUNNEL_Y - jSR, minY); y <= Math.min(TUNNEL_Y + jSR, maxY); y++) {
                    double dy = y - TUNNEL_Y;
                    if (h2 + dy * dy <= sqJSR) {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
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
}
