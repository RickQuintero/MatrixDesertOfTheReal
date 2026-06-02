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
 * Human cultivation mega-towers — V3 spike redesign.
 *
 * SPIKE SYSTEM: Every RING_SPACING Y levels, ALL outer-wall blocks fire a spike
 * radially outward (horizontal only, perpendicular to cylinder surface).
 * Major rings (every 2nd ring cycle): spike length 4.
 * Minor rings (every 1st ring cycle): spike length 2.
 * Body = ruined_metal. Tip = red_machine_lantern.
 * Result: organized bands of thousands of red lights; sea-urchin silhouette.
 *
 * INTER-TOWER CABLES: Consecutive towers in a cultivation district are linked
 * by a 2-wide ruined_metal cable at ~40% tower height.
 */
public class MegaPodTowerFeature extends Feature<NoneFeatureConfiguration> {

    private static final int DISTRICT_SP  = 18;
    private static final int TOWERS_MAX   = 8;
    private static final int MIN_RADIUS   = 55;
    private static final int MAX_RADIUS   = 100;
    private static final int MIN_HEIGHT   = 280;
    private static final int MAX_HEIGHT   = 700;
    private static final int MAX_INF      = 26;  // covers DISTRICT_SP(18) offset + MAX_RADIUS(100)/16
    private static final int RING_SPACING  = 2;   // spike ring every 2 Y → very dense coverage
    private static final int GLOW_BAND_SP  = 10;  // full outer-face lantern band every 10 Y

    // NOTE: no instance fields — Feature singletons may be called from multiple threads.

    public MegaPodTowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // Local arrays — thread-safe (each call gets its own stack frame)
        int[] towerWX   = new int[TOWERS_MAX];
        int[] towerWZ   = new int[TOWERS_MAX];
        int[] towerH    = new int[TOWERS_MAX];
        int[] towerSurf = new int[TOWERS_MAX];

        for (int dX = chunkX - MAX_INF; dX <= chunkX + MAX_INF; dX++) {
            if (Math.floorMod(dX, DISTRICT_SP) != 0) continue;
            for (int dZ = chunkZ - MAX_INF; dZ <= chunkZ + MAX_INF; dZ++) {
                if (Math.floorMod(dZ, DISTRICT_SP) != 0) continue;
                if (hash01(seed, dX, dZ, 1) > 0.80) continue;

                int towerCount = 2 + (int)(hash01(seed, dX, dZ, 2) * (TOWERS_MAX - 1));

                for (int t = 0; t < towerCount; t++) {
                    towerWX[t] = dX * 16 + (int)(hash01(seed, dX + t * 3, dZ, 10 + t) * DISTRICT_SP * 16);
                    towerWZ[t] = dZ * 16 + (int)(hash01(seed, dX, dZ + t * 3, 20 + t) * DISTRICT_SP * 16);
                }

                for (int t = 0; t < towerCount; t++) {
                    int txc = towerWX[t];
                    int tzc = towerWZ[t];
                    if (Math.abs(txc - ((chunkX << 4) + 8)) > MAX_RADIUS + 32) continue;
                    if (Math.abs(tzc - ((chunkZ << 4) + 8)) > MAX_RADIUS + 32) continue;

                    int radius = MIN_RADIUS + (int)(hash01(seed, txc >> 4, tzc >> 4, 30) * (MAX_RADIUS - MIN_RADIUS + 1));
                    int height = MIN_HEIGHT + (int)(hash01(seed, txc >> 4, (tzc >> 4) + 1, 40) * (MAX_HEIGHT - MIN_HEIGHT + 1));
                    int sx     = clamp(txc, chunkX << 4, (chunkX << 4) + 15);
                    int sz     = clamp(tzc, chunkZ << 4, (chunkZ << 4) + 15);
                    int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
                    towerSurf[t] = surfY;
                    towerH[t]    = height;

                    buildTowerSlice(level, chunkX, chunkZ, txc, tzc, surfY, radius, height);
                }

                for (int t = 0; t < towerCount - 1; t++) {
                    int cableY = towerSurf[t] + (int)(towerH[t] * 0.40);
                    placeCable(level, chunkX, chunkZ,
                            towerWX[t], cableY, towerWZ[t],
                            towerWX[t + 1], towerWZ[t + 1]);
                }
            }
        }
        return true;
    }

    private void buildTowerSlice(WorldGenLevel level,
            int chunkX, int chunkZ, int txc, int tzc, int surfY, int radius, int height) {

        int startX   = chunkX << 4;
        int startZ   = chunkZ << 4;
        int maxBuild = level.getMaxBuildHeight() - 2;
        int minBuild = level.getMinBuildHeight() + 1;
        int topY     = Math.min(surfY + height, maxBuild);
        int baseY    = Math.max(surfY - 5, minBuild);

        double sqOuter = (double) radius * radius;
        double sqShell = (double)(radius - 4) * (radius - 4);
        double sqInner = (double)(radius - 6) * (radius - 6);
        double sqCore  = 9.0;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState chain    = Blocks.CHAIN.defaultBlockState();
        BlockState redMark  = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx   = wx - txc;
            double dxdx = dx * dx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - tzc;
                double h2 = dxdx + dz * dz;
                if (h2 > sqOuter) continue;

                boolean isOuter = h2 > sqShell;
                boolean isShell = !isOuter && h2 > sqInner;
                boolean isVoid  = !isShell && h2 > sqCore;
                boolean isCore  = h2 <= sqCore;

                for (int y = baseY; y <= topY; y++) {
                    int relY = y - surfY;

                    if (isOuter) {
                        // ---- Full outer-face glow band (every GLOW_BAND_SP Y) ----
                        // These cover the entire circumference with lanterns, creating
                        // bright visible rings visible from hundreds of blocks away.
                        boolean isGlowBand = (relY > 3 && relY % GLOW_BAND_SP == 0);
                        if (isGlowBand && h2 >= sqOuter * 0.88) {
                            level.setBlock(new BlockPos(wx, y, wz), lantern, 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        }

                        // ---- Outward spike rings (every RING_SPACING Y) ----
                        if (relY > 4 && relY % RING_SPACING == 0) {
                            int ringIdx  = relY / RING_SPACING;
                            // Major spike (every 3rd ring): length 6, 2 lantern blocks at tip
                            // Minor spike (every 2nd ring): length 4, 2 lantern blocks at tip
                            // Tiny  spike (other):          length 2, 1 lantern at tip
                            int spikeLen;
                            if (ringIdx % 6 == 0)      spikeLen = 6;
                            else if (ringIdx % 3 == 0) spikeLen = 4;
                            else                       spikeLen = 2;

                            double dist = Math.sqrt(h2);
                            double ndx  = dx / dist;
                            double ndz  = dz / dist;

                            for (int s = 1; s <= spikeLen; s++) {
                                int spx = wx + (int) Math.round(ndx * s);
                                int spz = wz + (int) Math.round(ndz * s);
                                int slx = spx - startX;
                                int slz = spz - startZ;
                                if (slx < 0 || slx > 15 || slz < 0 || slz > 15) continue;
                                // Last 2 blocks are lanterns for all spike lengths >= 2
                                boolean isLantern = (s >= spikeLen - 1);
                                level.setBlock(new BlockPos(spx, y, spz),
                                        isLantern ? lantern : metal, 2);
                            }
                        }

                    } else if (isShell) {
                        level.setBlock(new BlockPos(wx, y, wz),
                                (relY % 25 == 0) ? redMark : metal, 2);
                    } else if (isVoid) {
                        level.setBlock(new BlockPos(wx, y, wz),
                                (relY % 25 == 0) ? concrete : air, 2);
                    } else if (isCore) {
                        level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                        if ((int) dx == 0 && (int) dz == 0 && y % 3 == 0) {
                            level.setBlock(new BlockPos(wx, y, wz), chain, 2);
                        }
                    }
                }

                if (isOuter || isShell) {
                    for (int y = surfY - 5; y < surfY; y++) {
                        if (y >= minBuild) level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                }
            }
        }
    }

    private static void placeCable(WorldGenLevel level,
            int chunkX, int chunkZ, int x1, int cableY, int z1, int x2, int z2) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        int minY   = level.getMinBuildHeight() + 1;
        int maxY   = level.getMaxBuildHeight() - 1;
        if (cableY < minY || cableY > maxY) return;

        double dx = x2 - x1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1) return;
        double ndx = dx / len, ndz = dz / len;

        BlockState metal = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();

        for (int s = 0; s <= (int) Math.ceil(len); s++) {
            int wx = x1 + (int) Math.round(ndx * s);
            int wz = z1 + (int) Math.round(ndz * s);
            int lx = wx - startX, lz = wz - startZ;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            level.setBlock(new BlockPos(wx, cableY,     wz), metal, 2);
            level.setBlock(new BlockPos(wx, cableY + 1, wz), metal, 2);
        }
    }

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