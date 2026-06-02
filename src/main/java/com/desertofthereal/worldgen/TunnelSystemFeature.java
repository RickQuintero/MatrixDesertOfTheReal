package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * THE primary underground transport network. Replaces TunnelNetworkFeature.
 *
 * Hierarchy (all on a single plane at Y = 0 — about 63 blocks underground):
 *   MICRO  — every  4 chunks, radius  7 (diameter ~15)
 *   MAIN   — every  8 chunks, radius 12 (diameter ~25)
 *   ARTERY — every 16 chunks, radius 20 (diameter ~40)
 *
 * Because all three scales share the same centre Y, overlapping cylinders
 * blend naturally into smooth open areas. At MAIN×MAIN and ARTERY×ARTERY
 * crossings an additional sphere junction chamber is carved so the
 * intersection feels like a designed interchange, not a broken cave.
 *
 * Aesthetics:
 *   - Ruined_concrete floor, polished_deepslate ceiling ring
 *   - Ruined_metal arches every 12 blocks along the tunnel axis
 *   - Dim_light nodes at artery/main junctions
 *   - Chain columns in artery-scale centres
 */
public class TunnelSystemFeature extends Feature<NoneFeatureConfiguration> {

    // ---- Network parameters ----
    private static final int MICRO_SP  = 4;    private static final int MICRO_R  = 7;
    private static final int MAIN_SP   = 8;    private static final int MAIN_R   = 12;
    private static final int ARTERY_SP = 16;   private static final int ARTERY_R = 20;
    private static final int TUNNEL_Y  = 0;    // world Y where the network runs
    private static final int MAX_INF   = (ARTERY_R / 16) + 3;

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

        // 1. Carve junction spheres first (larger openings at crossings)
        carveJunctions(level, chunkX, chunkZ);

        // 2. Carve tunnel cylinders (extend from the junction openings)
        processScale(level, seed, chunkX, chunkZ, MICRO_SP,  MICRO_R,  false);
        processScale(level, seed, chunkX, chunkZ, MAIN_SP,   MAIN_R,   true);
        processScale(level, seed, chunkX, chunkZ, ARTERY_SP, ARTERY_R, true);

        return true;
    }

    // -----------------------------------------------------------------------
    // Junction spheres at MAIN×MAIN and ARTERY×ARTERY crossings
    // -----------------------------------------------------------------------

    private void carveJunctions(WorldGenLevel level, int chunkX, int chunkZ) {
        int inf = MAX_INF + 2;

        for (int ez = chunkZ - inf; ez <= chunkZ + inf; ez++) {
            int r1 = getTunnelRadius(ez, true);  // E-W route radius (or 0 if none)
            if (r1 == 0) continue;
            int jz = ez * 16 + 8;

            for (int ex = chunkX - inf; ex <= chunkX + inf; ex++) {
                int r2 = getTunnelRadius(ex, false); // N-S route radius (or 0 if none)
                if (r2 == 0) continue;
                int jx = ex * 16 + 8;

                // Only carve junctions at MAIN or ARTERY scale (skip micro×micro)
                int bigR = Math.max(r1, r2);
                if (bigR < MAIN_R) continue;

                int jRadius = (int)(bigR * 1.35) + 3;
                carveSphere(level, chunkX, chunkZ, jx, TUNNEL_Y, jz, jRadius);

                // At ARTERY×ARTERY crossings: add a deliberate vertical shaft
                // connecting the tunnel network to the surface (and deep underground)
                if (r1 == ARTERY_R && r2 == ARTERY_R) {
                    carveJunctionShaft(level, chunkX, chunkZ, jx, jz);
                }
            }
        }
    }

    /** Returns the tunnel radius for a route at this index (0 = no route). */
    private static int getTunnelRadius(int routeIdx, boolean ewAxis) {
        if (Math.floorMod(routeIdx, ARTERY_SP) == 0) return ARTERY_R;
        if (Math.floorMod(routeIdx, MAIN_SP)   == 0) return MAIN_R;
        return 0; // don't sphere-junction micro tunnels
    }

    // -----------------------------------------------------------------------
    // Cylindrical tunnel carving
    // -----------------------------------------------------------------------

    private void processScale(WorldGenLevel level, long seed,
            int chunkX, int chunkZ, int spacing, int radius, boolean decorate) {

        int inf = (radius / 16) + 2;

        for (int routeZ = chunkZ - inf; routeZ <= chunkZ + inf; routeZ++) {
            if (Math.floorMod(routeZ, spacing) != 0) continue;
            carveEW(level, seed, chunkX, chunkZ, routeZ * 16 + 8, TUNNEL_Y, radius, decorate);
        }

        for (int routeX = chunkX - inf; routeX <= chunkX + inf; routeX++) {
            if (Math.floorMod(routeX, spacing) != 0) continue;
            carveNS(level, seed, chunkX, chunkZ, routeX * 16 + 8, TUNNEL_Y, radius, decorate);
        }
    }

    private void carveEW(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldZCenter, int tunnelY, int radius, boolean decorate) {

        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState floor    = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lz = 0; lz < 16; lz++) {
            int worldZ = startZ + lz;
            int dz = worldZ - worldZCenter;
            if ((double) dz * dz >= sqR) continue;

            double halfH = Math.sqrt(sqR - (double) dz * dz);
            int yLow  = Math.max((int) Math.ceil(tunnelY  - halfH), minY);
            int yHigh = Math.min((int) Math.floor(tunnelY + halfH), maxY);
            if (yLow >= yHigh) continue;

            for (int lx = 0; lx < 16; lx++) {
                int worldX = startX + lx;

                // Carve air
                for (int y = yLow + 1; y < yHigh; y++) {
                    level.setBlock(new BlockPos(worldX, y, worldZ), air, 2);
                }
                // Floor (concrete)
                level.setBlock(new BlockPos(worldX, yLow, worldZ), floor, 2);

                if (!decorate) continue;

                // Support ribs: metal arch every 12 blocks along X at wall surface
                if (worldX % 12 == 0 && Math.abs(dz) >= radius - 4) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }

                // Maintenance conduit: dim light nodes every 16 blocks on ceiling wall
                if (worldX % 16 == 0 && Math.abs(dz) >= radius - 3) {
                    level.setBlock(new BlockPos(worldX, yHigh - 2, worldZ), dim, 2);
                    level.setBlock(new BlockPos(worldX, tunnelY,    worldZ), dim, 2);
                }
            }
        }
    }

    private void carveNS(WorldGenLevel level, long seed, int chunkX, int chunkZ,
            int worldXCenter, int tunnelY, int radius, boolean decorate) {

        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        double sqR = (double) radius * radius;

        BlockState air   = Blocks.AIR.defaultBlockState();
        BlockState floor = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim   = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int worldX = startX + lx;
            int dx = worldX - worldXCenter;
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
                level.setBlock(new BlockPos(worldX, yLow, worldZ), floor, 2);

                if (!decorate) continue;

                if (worldZ % 12 == 0 && Math.abs(dx) >= radius - 4) {
                    for (int y = yLow + 1; y < yHigh; y++) {
                        level.setBlock(new BlockPos(worldX, y, worldZ), metal, 2);
                    }
                }

                if (worldZ % 16 == 0 && Math.abs(dx) >= radius - 3) {
                    level.setBlock(new BlockPos(worldX, yHigh - 2, worldZ), dim, 2);
                    level.setBlock(new BlockPos(worldX, tunnelY,    worldZ), dim, 2);
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Sphere carving (junction chambers)
    // -----------------------------------------------------------------------

    /**
     * Vertical access shaft at an ARTERY×ARTERY junction.
     * Radius 7 blocks, concrete walls with metal bands every 15 Y.
     * Extends from deep underground (minY) up through the surface.
     * The junction sphere handles the mid-section; this shaft connects
     * the network cleanly to both the surface above and deep rock below.
     */
    private static void carveJunctionShaft(WorldGenLevel level,
            int chunkX, int chunkZ, int wxc, int wzc) {

        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 3;
        int maxY   = level.getMaxBuildHeight() - 2;

        // Sample surface height at the nearest point within this chunk
        int sx     = Math.max(startX, Math.min(startX + 15, wxc));
        int sz     = Math.max(startZ, Math.min(startZ + 15, wzc));
        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);

        int shaftR  = 7;
        double sqO  = (double) shaftR * shaftR;
        double sqI  = (double)(shaftR - 2) * (shaftR - 2);

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqO) continue;
                boolean isWall = h2 > sqI;

                int topY = Math.min(surfY + 3, maxY);  // slightly above surface rim
                for (int y = minY; y <= topY; y++) {
                    if (isWall) {
                        level.setBlock(new BlockPos(wx, y, wz),
                                (y % 15 == 0) ? metal : concrete, 2);
                    } else {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }
            }
        }
    }

    private static void carveSphere(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wyc, int wzc, int radius) {

        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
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
}
