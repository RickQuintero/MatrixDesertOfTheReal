package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Human cultivation pod cluster.
 *
 * Every POD_CLUSTER_SP chunks (160 blocks) a cluster activates.
 * Each cluster places a loose grid of 4–9 pod towers made from
 * pod_casing blocks with:
 *   - pod_window grid on the surface
 *   - Red Machine Lantern glow rings every RING_SPACING Y (50 % surface coverage)
 *   - Outward radial lantern spikes (1–2 blocks) from every glow ring
 * Ground between towers: scorched_earth with small nutrient_fluid pools.
 */
public class PodClusterFeature extends Feature<NoneFeatureConfiguration> {

    private static final int POD_CLUSTER_SP = 10;   // cluster every 10 chunks = 160 blocks
    private static final int MAX_INF        = 5;
    private static final int MIN_TOWERS     = 4;
    private static final int MAX_TOWERS     = 9;
    private static final int RING_SPACING   = 2;    // glow+spike ring every 2 Y levels

    public PodClusterFeature(Codec<NoneFeatureConfiguration> codec) {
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
            if (Math.floorMod(cx, POD_CLUSTER_SP) != 0) continue;
            for (int cz = chunkZ - MAX_INF; cz <= chunkZ + MAX_INF; cz++) {
                if (Math.floorMod(cz, POD_CLUSTER_SP) != 0) continue;
                if (hash01(seed, cx, cz, 1) > 0.85) continue;

                int clusterWX = cx * 16 + 8;
                int clusterWZ = cz * 16 + 8;

                int gridW   = 2 + (int)(hash01(seed, cx, cz, 2) * 1.5);
                int gridH   = 2 + (int)(hash01(seed, cx, cz, 3) * 1.5);
                int spacing = 9 + (int)(hash01(seed, cx, cz, 4) * 4);

                int offX = -(gridW - 1) * spacing / 2;
                int offZ = -(gridH - 1) * spacing / 2;

                for (int gx = 0; gx < gridW; gx++) {
                    for (int gz = 0; gz < gridH; gz++) {
                        int towWX = clusterWX + offX + gx * spacing;
                        int towWZ = clusterWZ + offZ + gz * spacing;
                        int radius = 10 + (int)(hash01(seed, cx + gx, cz + gz, 20) * 9);
                        int height = 80 + (int)(hash01(seed, cx + gx * 3, cz + gz * 3, 21) * 80);
                        buildPodTower(level, chunkX, chunkZ, towWX, towWZ, radius, height);
                    }
                }

                placeGroundDetails(level, chunkX, chunkZ, clusterWX, clusterWZ, seed, cx, cz);
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private void buildPodTower(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int radius, int height) {

        int startX  = chunkX << 4;
        int startZ  = chunkZ << 4;
        int maxBld  = level.getMaxBuildHeight() - 2;
        int minBld  = level.getMinBuildHeight() + 1;
        int sx      = clamp(wxc, startX, startX + 15);
        int sz      = clamp(wzc, startZ, startZ + 15);
        int surfY   = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
        int topY    = Math.min(surfY + height, maxBld);

        double sqO    = (double) radius * radius;
        double sqI    = (double)(radius - 2) * (radius - 2);
        // Outer half of wall: blocks closer to the outer surface than inner surface
        double sqMid  = (sqI + sqO) * 0.5;

        BlockState casing   = Registration.POD_CASING.get().defaultBlockState();
        BlockState window   = Registration.POD_WINDOW.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqO) continue;

                boolean isWall     = (h2 >= sqI);
                boolean isOuterWall = (h2 >= sqMid);

                for (int y = Math.max(surfY - 2, minBld); y <= Math.min(topY, maxBld); y++) {
                    if (isWall) {
                        int relY     = y - surfY;
                        boolean isRingY = (relY > 2 && relY % RING_SPACING == 0);

                        BlockState mat;
                        if (isRingY && isOuterWall) {
                            mat = lantern;   // cultivation glow ring
                        } else {
                            // Pod window grid on non-lantern positions
                            boolean isPodWindow = (relY % 2 == 0) && isPodWindowPos(wx, wz, wxc, wzc, radius);
                            mat = isPodWindow ? window : casing;
                        }
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);

                        // Radial lantern spikes outward from glow rings
                        if (isRingY && isOuterWall) {
                            int ringIdx  = relY / RING_SPACING;
                            int spikeLen = (ringIdx % 3 == 0) ? 2 : 1;
                            double dist  = Math.sqrt(h2);
                            double ndx   = dx / dist;
                            double ndz   = dz / dist;
                            for (int s = 1; s <= spikeLen; s++) {
                                int spx = wx + (int) Math.round(ndx * s);
                                int spz = wz + (int) Math.round(ndz * s);
                                if (spx < startX || spx > startX + 15) continue;
                                if (spz < startZ || spz > startZ + 15) continue;
                                level.setBlock(new BlockPos(spx, y, spz), lantern, 2);
                            }
                        }

                    } else {
                        level.setBlock(new BlockPos(wx, y, wz), air, 2);
                    }
                }

                // Foundation and ground surface
                for (int y = surfY - 2; y < surfY; y++) {
                    if (y >= minBld) level.setBlock(new BlockPos(wx, y, wz), casing, 2);
                }
                if (!isWall) {
                    level.setBlock(new BlockPos(wx, surfY, wz), scorched, 2);
                }
            }
        }
    }

    private static boolean isPodWindowPos(int wx, int wz, int wxc, int wzc, int radius) {
        double angle  = Math.atan2(wz - wzc, wx - wxc);
        double arcPos = ((angle + Math.PI) / (2 * Math.PI)) * (2 * Math.PI * radius);
        int spikeIdx  = (int)(arcPos / 4.5);
        return (spikeIdx % 2 == 0);
    }

    private void placeGroundDetails(WorldGenLevel level, int chunkX, int chunkZ,
            int clusterWX, int clusterWZ, long seed, int cx, int cz) {

        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 1;

        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        BlockState fluid    = Registration.NUTRIENT_FLUID.get().defaultBlockState();

        int poolCount = 1 + (int)(hash01(seed, cx, cz, 50) * 2);
        for (int p = 0; p < poolCount; p++) {
            int px = clusterWX + (int)(hash01(seed, cx + p * 11, cz, 51) * 30) - 15;
            int pz = clusterWZ + (int)(hash01(seed, cx, cz + p * 11, 52) * 30) - 15;
            int poolR = 2 + (int)(hash01(seed, cx + p, cz + p, 53) * 3);

            for (int ddx = -poolR; ddx <= poolR; ddx++) {
                for (int ddz = -poolR; ddz <= poolR; ddz++) {
                    if (ddx*ddx + ddz*ddz > poolR*poolR) continue;
                    int wx = px + ddx, wz = pz + ddz;
                    int lx = wx - startX, lz = wz - startZ;
                    if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                    int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
                    if (surfY < minY) continue;
                    level.setBlock(new BlockPos(wx, surfY - 1, wz), scorched, 2);
                    level.setBlock(new BlockPos(wx, surfY, wz), fluid, 2);
                }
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
