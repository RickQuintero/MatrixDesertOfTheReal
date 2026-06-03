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
 * Machine City megastructure generator.
 *
 * Three archetypal forms from the reference art:
 *
 *  A) DOME PROCESSOR  (40%) — Wide circular base platform + central hemisphere
 *     dome + elevated orbital ring encircling the dome. Dense dim_light arrays
 *     on dome and ring surfaces. Machine cable columns at cardinal positions.
 *
 *  B) STEPPED PYRAMID  (35%) — Five concentric disc tiers of decreasing radius.
 *     Each tier 12 blocks tall. Outer face of every tier is wall-to-wall
 *     dim_light every 3 Y. Metal top-cap per tier. Total height ~60 blocks,
 *     very wide base (45-60 block radius). Looks like a machine ziggurat.
 *
 *  C) MULTI-RING TOWER  (25%) — Tall narrow shaft (radius 12) rising 150-220
 *     blocks. Four orbital rings at 25 %, 45 %, 65 %, 82 % of shaft height.
 *     Each ring: outer radius = shaft + 40. Dense dim_light on outer rim of
 *     every ring. Machine cable columns link consecutive rings at cardinal
 *     compass positions.
 *
 * All forms:
 *   - No redstone lamps, no random cylinders.
 *   - Only dim_light, ruined_metal, ruined_concrete, machine_cable.
 *   - Structures are large enough to dominate the skyline (45-60 block base radius).
 *   - SPACING = 8 chunks → cities feel dense and overlapping.
 *   - 35 % activation → frequent enough to make the biome feel urban.
 */
public class MachineCityFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING = 8;   // one structure per 8-chunk district = 128 blocks
    private static final int MAX_INF = 9;   // covers max structure radius (60) + SPACING/2

    public MachineCityFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int gx = chunkX - MAX_INF; gx <= chunkX + MAX_INF; gx++) {
            if (Math.floorMod(gx, SPACING) != 0) continue;
            for (int gz = chunkZ - MAX_INF; gz <= chunkZ + MAX_INF; gz++) {
                if (Math.floorMod(gz, SPACING) != 0) continue;
                if (hash01(seed, gx, gz, 1) > 0.35) continue;   // 35 % density

                int wxc   = gx * 16 + 8;
                int wzc   = gz * 16 + 8;
                int sx    = clamp(wxc, chunkX << 4, (chunkX << 4) + 15);
                int sz    = clamp(wzc, chunkZ << 4, (chunkZ << 4) + 15);
                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
                int baseR = 45 + (int)(hash01(seed, gx, gz, 3) * 15);   // 45-60

                double typeVal = hash01(seed, gx, gz, 2);
                if      (typeVal < 0.40) buildDomeProcessor(level, chunkX, chunkZ, wxc, wzc, surfY, baseR);
                else if (typeVal < 0.75) buildSteppedPyramid(level, chunkX, chunkZ, wxc, wzc, surfY, baseR);
                else                     buildMultiRingTower(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, seed, gx, gz);
            }
        }
        return true;
    }

    // =========================================================================
    // TYPE A: DOME PROCESSOR
    // Wide base platform + hemispherical dome + single orbital ring
    // =========================================================================
    private void buildDomeProcessor(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2;
        int minBld = level.getMinBuildHeight() + 1;

        int domeR  = baseR / 2;           // dome hemisphere radius (~22-30)
        int ringH  = 10;                  // ring thickness (blocks tall)
        int ringCY = surfY + domeR;       // ring centre-Y = dome equator height
        int ringIR = domeR + 3;           // ring inner radius (just outside dome)
        int ringOR = domeR + 42;          // ring outer radius

        double sqBase  = (double) baseR * baseR;
        double sqDome  = (double) domeR * domeR;
        double sqRingO = (double) ringOR * ringOR;
        double sqRingI = (double) ringIR * ringIR;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState cable    = Registration.MACHINE_CABLE.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;

                if (h2 > sqRingO) continue;

                double dist = Math.sqrt(h2);

                // ── Base circular platform (5 blocks tall) ──
                if (h2 <= sqBase) {
                    boolean isRim = (dist >= baseR * 0.90);
                    for (int y = Math.max(surfY - 3, minBld); y <= surfY + 5; y++) {
                        int relY = y - surfY;
                        if (relY < 0) {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        } else {
                            // Platform surface: dim_light grid every 5 blocks on top
                            if (relY == 5 && ((int) dist) % 5 == 0) {
                                level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                            } else if (isRim) {
                                level.setBlock(new BlockPos(wx, y, wz), (relY == 5) ? metal : concrete, 2);
                            } else {
                                level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                            }
                        }
                    }
                }

                // ── Central hemisphere dome ──
                if (h2 <= sqDome) {
                    int domeTopY = surfY + domeR;
                    for (int y = surfY + 5; y <= Math.min(domeTopY, maxBld); y++) {
                        double relY  = y - surfY;
                        double crossR = Math.sqrt(Math.max(0, sqDome - relY * relY));
                        boolean isShell = (dist >= crossR - 3);

                        if (dist > crossR) {
                            level.setBlock(new BlockPos(wx, y, wz), air, 2);
                            continue;
                        }
                        BlockState mat;
                        if (isShell) {
                            // Dome shell: dense dim_lights every 4 Y on outer face
                            mat = ((int) relY % 4 == 0) ? dim : concrete;
                        } else {
                            // Dome interior hollow — occasional dim_light pillars
                            mat = (dist < 3 && (int) relY % 8 == 0) ? dim : air;
                        }
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                    }
                }

                // ── Orbital ring (torus cross-section) ──
                if (h2 >= sqRingI && h2 <= sqRingO) {
                    int ringBot = ringCY - ringH / 2;
                    int ringTop = Math.min(ringCY + ringH / 2, maxBld);
                    boolean isOuterRim = (dist >= ringOR * 0.90);

                    for (int y = Math.max(ringBot, minBld); y <= ringTop; y++) {
                        int pos = y - ringBot;
                        BlockState mat;
                        if (pos == 0 || pos == ringH) {
                            mat = metal;                        // cap plates
                        } else if (isOuterRim) {
                            mat = (pos % 2 == 0) ? dim : concrete;  // dense dim rim
                        } else {
                            mat = (pos == ringH / 2) ? dim : concrete;
                        }
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                    }
                }

                // ── Machine cable columns at N/S/E/W connecting ring to dome ──
                double colR = (ringIR + ringOR) / 2.0;
                boolean isEWCol = Math.abs(dz) < 2.0 && Math.abs(Math.abs(dx) - colR) < 2.5;
                boolean isNSCol = Math.abs(dx) < 2.0 && Math.abs(Math.abs(dz) - colR) < 2.5;
                if ((isEWCol || isNSCol) && h2 >= sqRingI && h2 <= sqRingO) {
                    // Vertical cable from platform top to ring bottom
                    int colTop = ringCY - ringH / 2 - 1;
                    for (int y = surfY + 6; y <= Math.min(colTop, maxBld); y++) {
                        level.setBlock(new BlockPos(wx, y, wz), cable, 2);
                    }
                }
            }
        }
    }

    // =========================================================================
    // TYPE B: STEPPED MACHINE PYRAMID
    // Five concentric disc tiers, outer face wall-to-wall dim_light
    // =========================================================================
    private void buildSteppedPyramid(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2;
        int minBld = level.getMinBuildHeight() + 1;
        final int NUM_TIERS = 5, TIER_H = 12;

        double sqBase = (double) baseR * baseR;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dx * dx + dz * dz;
                if (h2 > sqBase) continue;

                double dist = Math.sqrt(h2);

                // Find the highest tier this column is inside
                int topTier = -1;
                for (int t = 0; t < NUM_TIERS; t++) {
                    double tierR = baseR * Math.pow(0.76, t);
                    if (dist <= tierR) topTier = t;
                }
                if (topTier < 0) continue;

                int columnTopY = Math.min(surfY + (topTier + 1) * TIER_H, maxBld);

                for (int y = Math.max(surfY - 2, minBld); y <= columnTopY; y++) {
                    int relY      = y - surfY;
                    int thisTier  = clamp(relY / TIER_H, 0, NUM_TIERS - 1);
                    int posInTier = relY - thisTier * TIER_H;
                    double tierR  = baseR * Math.pow(0.76, thisTier);
                    boolean isOuter = (dist >= tierR * 0.86);
                    boolean isTop   = (posInTier == TIER_H - 1);

                    BlockState mat;
                    if (isOuter) {
                        // Outer face: dense dim_light every 3 Y, metal top cap
                        mat = isTop ? metal : (posInTier % 3 == 0 ? dim : concrete);
                    } else {
                        mat = isTop ? metal : concrete;
                    }
                    level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                }
            }
        }
    }

    // =========================================================================
    // TYPE C: MULTI-RING TOWER
    // Tall narrow shaft + four orbital rings + machine_cable inter-ring columns
    // =========================================================================
    private void buildMultiRingTower(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR, long seed, int gx, int gz) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2;
        int minBld = level.getMinBuildHeight() + 1;

        int coreR  = 12;
        int height = 150 + (int)(hash01(seed, gx, gz, 5) * 70);  // 150-220
        int topY   = Math.min(surfY + height, maxBld);

        int ringIR = coreR + 4;
        int ringOR = coreR + 40;        // ~52 max, within baseR when baseR≥52
        int ringH  = 10;

        // Four rings at 25 %, 45 %, 65 %, 82 % of shaft height
        double[] ringFracs = {0.25, 0.45, 0.65, 0.82};
        int[]    ringCYs   = new int[4];
        for (int i = 0; i < 4; i++) ringCYs[i] = surfY + (int)(height * ringFracs[i]);

        double sqCoreO = (double) coreR * coreR;
        double sqCoreI = (double)(coreR - 3) * (coreR - 3);
        double sqRingO = (double) ringOR * ringOR;
        double sqRingI = (double) ringIR * ringIR;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState cable    = Registration.MACHINE_CABLE.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc, dxdx = dx * dx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double dz = wz - wzc;
                double h2 = dxdx + dz * dz;

                if (h2 > sqRingO) continue;

                double dist = Math.sqrt(h2);

                // ── Shaft ──
                if (h2 <= sqCoreO) {
                    boolean isWall = h2 > sqCoreI;
                    for (int y = Math.max(surfY - 3, minBld); y <= topY; y++) {
                        int relY = y - surfY;
                        if (isWall) {
                            if (relY % 8 == 0 && h2 >= sqCoreO * 0.88) {
                                level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                            } else if (relY % 8 == 4) {
                                level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                            } else {
                                level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                            }
                        } else {
                            // Hollow interior
                            level.setBlock(new BlockPos(wx, y, wz), air, 2);
                        }
                    }
                    // Foundation
                    for (int y = surfY - 3; y < surfY; y++) {
                        if (y >= minBld) level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                }

                // ── Rings ──
                if (h2 >= sqRingI && h2 <= sqRingO) {
                    boolean isOuterRim = (dist >= ringOR * 0.88);

                    for (int ri = 0; ri < 4; ri++) {
                        int rBot = ringCYs[ri] - ringH / 2;
                        int rTop = Math.min(ringCYs[ri] + ringH / 2, maxBld);
                        for (int y = Math.max(rBot, minBld); y <= rTop; y++) {
                            int pos = y - rBot;
                            BlockState mat;
                            if (pos == 0 || pos == ringH) {
                                mat = metal;
                            } else if (isOuterRim) {
                                mat = (pos % 2 == 0) ? dim : concrete;  // dense outer glow
                            } else {
                                mat = (pos == ringH / 2) ? dim : concrete;
                            }
                            level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                        }
                    }

                    // ── Vertical cable columns between consecutive rings ──
                    double colR = ringIR + (ringOR - ringIR) * 0.6;
                    boolean isEWCol = Math.abs(dz) < 2.0 && Math.abs(Math.abs(dx) - colR) < 2.5;
                    boolean isNSCol = Math.abs(dx) < 2.0 && Math.abs(Math.abs(dz) - colR) < 2.5;
                    if (isEWCol || isNSCol) {
                        for (int ri = 0; ri < 3; ri++) {
                            int cBot = ringCYs[ri] + ringH / 2 + 1;
                            int cTop = Math.min(ringCYs[ri + 1] - ringH / 2 - 1, maxBld);
                            for (int y = Math.max(cBot, minBld); y <= cTop; y++) {
                                level.setBlock(new BlockPos(wx, y, wz), cable, 2);
                            }
                        }
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────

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
