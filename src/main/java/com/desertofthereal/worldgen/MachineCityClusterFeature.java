package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dense machine-city cluster generator.
 *
 * Cluster centers every CLUSTER_SP chunks (192 blocks). Each active cluster
 * contains 8–20 towers within a 60-block radius, varying in height, radius,
 * and ring spacing. Towers connect at ground level via 1-block-wide
 * ruined_metal cable traces between the nearest pairs.
 *
 * Architecture: ruined_concrete walls, ruined_metal structural bands,
 * dim_light nodes at band intersections. No two towers are identical.
 */
public class MachineCityClusterFeature extends Feature<NoneFeatureConfiguration> {

    private static final int CLUSTER_SP   = 12;   // cluster every 12 chunks = 192 blocks
    private static final int CLUSTER_R    = 60;   // max tower position offset from centre
    private static final int MAX_TOWERS   = 18;
    private static final int MAX_INF      = (CLUSTER_R / 16) + 5;

    public MachineCityClusterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int cx = chunkX - MAX_INF; cx <= chunkX + MAX_INF; cx++) {
            if (Math.floorMod(cx, CLUSTER_SP) != 0) continue;
            for (int cz = chunkZ - MAX_INF; cz <= chunkZ + MAX_INF; cz++) {
                if (Math.floorMod(cz, CLUSTER_SP) != 0) continue;
                if (hash01(seed, cx, cz, 1) > 0.65) continue; // 35 % of clusters active

                int towCount = 8 + (int)(hash01(seed, cx, cz, 2) * (MAX_TOWERS - 8));
                int clusterWX = cx * 16 + 8;
                int clusterWZ = cz * 16 + 8;

                // Pre-compute tower centres for cable connections
                int[] twx = new int[towCount];
                int[] twz = new int[towCount];

                for (int t = 0; t < towCount; t++) {
                    // Towers clump denser near the cluster centre
                    double ang  = hash01(seed, cx * 31 + t, cz, 10 + t) * 2 * Math.PI;
                    double dist = hash01(seed, cx, cz * 31 + t, 20 + t) * CLUSTER_R;
                    dist = dist * dist / CLUSTER_R;   // quadratic bias → denser core
                    twx[t] = clusterWX + (int)(Math.cos(ang) * dist);
                    twz[t] = clusterWZ + (int)(Math.sin(ang) * dist);

                    // Tower-specific parameters (each tower unique)
                    int radius     = 4  + (int)(hash01(seed, cx + t, cz + t, 30) * 11); // 4-14
                    int height     = 30 + (int)(hash01(seed, cx + t * 7, cz, 31) * 51); // 30-80
                    int ringSpacing = 4 + (int)(hash01(seed, cx, cz + t * 7, 32) * 3);  // 4-6

                    buildTower(level, chunkX, chunkZ, twx[t], twz[t], radius, height, ringSpacing);
                }

                // Ground-level cable traces between close tower pairs
                for (int a = 0; a < towCount - 1; a++) {
                    for (int b = a + 1; b < Math.min(towCount, a + 4); b++) {
                        int dx = twx[b] - twx[a], dz = twz[b] - twz[a];
                        if (dx*dx + dz*dz > 40*40) continue; // only connect close towers
                        drawCable(level, chunkX, chunkZ, twx[a], twz[a], twx[b], twz[b]);
                    }
                }
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private void buildTower(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int radius, int height, int ringSpacing) {

        int startX  = chunkX << 4;
        int startZ  = chunkZ << 4;
        int maxBld  = level.getMaxBuildHeight() - 2;
        int minBld  = level.getMinBuildHeight() + 1;
        int sx      = clamp(wxc, startX, startX + 15);
        int sz      = clamp(wzc, startZ, startZ + 15);
        int surfY   = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
        int topY    = Math.min(surfY + height, maxBld);
        int baseY   = Math.max(surfY - 3, minBld);

        double sqO = (double) radius * radius;
        double sqI = (double)(radius - 2) * (radius - 2);

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqO) continue;

                boolean isWall = h2 > sqI;

                for (int y = baseY; y <= topY; y++) {
                    int relY = y - surfY;
                    if (isWall) {
                        // Structural metal ring at ringSpacing intervals
                        if (relY > 0 && relY % ringSpacing == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                            // Dim light at exterior face of ring
                            if (h2 >= sqO * 0.88) {
                                level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                            }
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }
                    } else {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }

                // Flat cap at tower top
                if (isWall || !isWall) {
                    level.setBlock(new BlockPos(wx, topY + 1, wz), concrete, 2);
                    if (isWall) {
                        // Small raised rim
                        level.setBlock(new BlockPos(wx, topY + 2, wz), metal, 2);
                    }
                }

                // Foundation
                for (int y = surfY - 3; y < surfY; y++) {
                    if (y >= minBld && h2 <= sqO) {
                        level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                }
            }
        }
    }

    /** 1-block-wide Bresenham cable trace at ground level. */
    private void drawCable(WorldGenLevel level, int chunkX, int chunkZ,
            int x1, int z1, int x2, int z2) {

        int startX  = chunkX << 4;
        int startZ  = chunkZ << 4;
        int minY    = level.getMinBuildHeight() + 1;
        int maxY    = level.getMaxBuildHeight() - 1;

        // Cable traces use machine_cable (Y axis — vertical block used horizontally at surface)
        BlockState metal = Registration.MACHINE_CABLE.get().defaultBlockState();

        int dx = x2 - x1, dz = z2 - z1;
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        if (steps == 0) return;

        for (int s = 0; s <= steps; s++) {
            int wx = x1 + (int) Math.round((double) dx * s / steps);
            int wz = z1 + (int) Math.round((double) dz * s / steps);
            int lx = wx - startX, lz = wz - startZ;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
            if (surfY >= minY && surfY <= maxY) {
                level.setBlock(new BlockPos(wx, surfY, wz), metal, 2);
            }
        }
    }

    // -----------------------------------------------------------------------

    private static double hash01(long s, int x, int z, int salt) {
        long h = s ^ ((long) x * 6364136223846793005L)
                   ^ ((long) z * 1442695040888963407L)
                   ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL; h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
