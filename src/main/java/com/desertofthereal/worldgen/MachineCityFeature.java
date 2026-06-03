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
 * Three archetypal primary forms + overlapping satellite structures.
 * Machine circuit board panels cover key surfaces (walls, ring faces, tier tops).
 *
 * Primary forms:
 *  A) DOME PROCESSOR  (40%) — platform + hemisphere dome + orbital ring.
 *     Circuit boards tile the dome shell and ring outer face.
 *     Satellite: a smaller secondary ring structure at +20 offset.
 *
 *  B) STEPPED PYRAMID  (35%) — 5 concentric disc tiers.
 *     Circuit boards on outer face of each tier (alternating variants per tier).
 *     Satellite: a cylinder spire rising from tier-2 position.
 *
 *  C) MULTI-RING TOWER  (25%) — tall shaft + 4 orbital rings + cable columns.
 *     Circuit boards on shaft exterior and ring surfaces.
 *     Satellite: a secondary smaller multi-ring tower offset by 15 blocks.
 */
public class MachineCityFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING = 8;
    private static final int MAX_INF = 9;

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
                if (hash01(seed, gx, gz, 1) > 0.35) continue;

                int wxc   = gx * 16 + 8;
                int wzc   = gz * 16 + 8;
                int sx    = clamp(wxc, chunkX << 4, (chunkX << 4) + 15);
                int sz    = clamp(wzc, chunkZ << 4, (chunkZ << 4) + 15);
                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
                int baseR = 45 + (int)(hash01(seed, gx, gz, 3) * 15);

                double typeVal = hash01(seed, gx, gz, 2);
                if      (typeVal < 0.40) buildDomeProcessor(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, seed, gx, gz);
                else if (typeVal < 0.75) buildSteppedPyramid(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, seed, gx, gz);
                else                     buildMultiRingTower(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, seed, gx, gz);
            }
        }
        return true;
    }

    // ── shared helpers ────────────────────────────────────────────────────────

    /** Pick circuit board variant (0-2) deterministically from world position. */
    private static BlockState circuit(WorldGenLevel level, int wx, int wy, int wz) {
        long h = ((long) wx * 6364136223846793005L)
               ^ ((long) wy * 1442695040888963407L)
               ^ ((long) wz * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L; h ^= h >>> 31;
        int v = (int)(Math.abs(h) % 3);
        return switch (v) {
            case 0  -> Registration.MACHINE_CIRCUIT_BOARD_0.get().defaultBlockState();
            case 1  -> Registration.MACHINE_CIRCUIT_BOARD_1.get().defaultBlockState();
            default -> Registration.MACHINE_CIRCUIT_BOARD_2.get().defaultBlockState();
        };
    }

    // =========================================================================
    // TYPE A: DOME PROCESSOR + secondary ring satellite
    // =========================================================================
    private void buildDomeProcessor(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR, long seed, int gx, int gz) {

        doDome(level, chunkX, chunkZ, wxc, wzc, surfY, baseR);

        // Satellite: smaller secondary ring offset in a hash-determined direction
        int satDist = 22;
        double satAngle = hash01(seed, gx, gz, 7) * 2 * Math.PI;
        int satWX = wxc + (int)(Math.cos(satAngle) * satDist);
        int satWZ = wzc + (int)(Math.sin(satAngle) * satDist);
        int satR  = baseR / 2;
        int satSX = clamp(satWX, chunkX << 4, (chunkX << 4) + 15);
        int satSZ = clamp(satWZ, chunkZ << 4, (chunkZ << 4) + 15);
        int satSurf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, satSX, satSZ);
        doDome(level, chunkX, chunkZ, satWX, satWZ, satSurf, satR);
    }

    private void doDome(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2;
        int minBld = level.getMinBuildHeight() + 1;

        int domeR  = baseR / 2;
        int ringH  = 10;
        int ringCY = surfY + domeR;
        int ringIR = domeR + 3;
        int ringOR = domeR + 42;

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

                // ── Base circular platform ──
                if (h2 <= sqBase) {
                    boolean isRim = (dist >= baseR * 0.90);
                    for (int y = Math.max(surfY - 3, minBld); y <= surfY + 5; y++) {
                        int relY = y - surfY;
                        if (relY < 0) {
                            level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        } else if (relY == 5) {
                            // Top surface: circuit board grid every 4 blocks
                            boolean isCircuit = ((int) Math.round(dist)) % 4 == 0;
                            level.setBlock(new BlockPos(wx, y, wz),
                                    isCircuit ? circuit(level, wx, y, wz) : (isRim ? metal : concrete), 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz),
                                    isRim ? concrete : concrete, 2);
                        }
                    }
                }

                // ── Hemisphere dome ──
                if (h2 <= sqDome) {
                    int domeTopY = surfY + domeR;
                    for (int y = surfY + 5; y <= Math.min(domeTopY, maxBld); y++) {
                        double relY   = y - surfY;
                        double crossR = Math.sqrt(Math.max(0, sqDome - relY * relY));
                        if (dist > crossR) { level.setBlock(new BlockPos(wx, y, wz), air, 2); continue; }

                        boolean isShell = (dist >= crossR - 3);
                        BlockState mat;
                        if (isShell) {
                            // Circuit board panels every 4 Y on dome shell
                            boolean isCircuitRow = ((int) relY % 4 == 0) && dist >= crossR - 1.5;
                            mat = isCircuitRow ? circuit(level, wx, y, wz)
                                : ((int) relY % 4 == 1) ? dim : concrete;
                        } else {
                            mat = (dist < 3 && (int) relY % 8 == 0) ? dim : air;
                        }
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                    }
                }

                // ── Orbital ring ──
                if (h2 >= sqRingI && h2 <= sqRingO) {
                    int ringBot = ringCY - ringH / 2;
                    int ringTop = Math.min(ringCY + ringH / 2, maxBld);
                    boolean isOuterRim = (dist >= ringOR * 0.90);

                    for (int y = Math.max(ringBot, minBld); y <= ringTop; y++) {
                        int pos = y - ringBot;
                        BlockState mat;
                        if (pos == 0 || pos == ringH)     mat = metal;
                        else if (isOuterRim)               mat = (pos % 2 == 0) ? circuit(level, wx, y, wz) : dim;
                        else                               mat = (pos == ringH / 2) ? dim : concrete;
                        level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                    }
                }

                // ── Cardinal cable columns from platform to ring ──
                double colR = (ringIR + ringOR) / 2.0;
                boolean isEW = Math.abs(dz) < 2.0 && Math.abs(Math.abs(dx) - colR) < 2.5;
                boolean isNS = Math.abs(dx) < 2.0 && Math.abs(Math.abs(dz) - colR) < 2.5;
                if ((isEW || isNS) && h2 >= sqRingI && h2 <= sqRingO) {
                    int colTop = ringCY - ringH / 2 - 1;
                    for (int y = surfY + 6; y <= Math.min(colTop, maxBld); y++) {
                        level.setBlock(new BlockPos(wx, y, wz), cable, 2);
                    }
                }
            }
        }
    }

    // =========================================================================
    // TYPE B: STEPPED MACHINE PYRAMID + cylinder spire satellite
    // =========================================================================
    private void buildSteppedPyramid(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR, long seed, int gx, int gz) {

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

                int topTier = -1;
                for (int t = 0; t < NUM_TIERS; t++) {
                    if (dist <= baseR * Math.pow(0.76, t)) topTier = t;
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
                        // Circuit board variant matches tier index for visual distinction
                        boolean useCircuit = (posInTier % 3 == 0);
                        if (useCircuit && !isTop) {
                            mat = circuit(level, wx, y, wz);
                        } else {
                            mat = isTop ? metal : (posInTier % 3 == 1 ? dim : concrete);
                        }
                    } else if (isTop) {
                        // Top surface of tier: scattered circuit boards
                        boolean topCircuit = ((int) Math.round(dist)) % 3 == 0;
                        mat = topCircuit ? circuit(level, wx, y, wz) : metal;
                    } else {
                        mat = concrete;
                    }
                    level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                }
            }
        }

        // Satellite: cylinder spire rising from tier-2 position, offset to the side
        double satAngle = hash01(seed, gx, gz, 9) * 2 * Math.PI;
        double satDist  = baseR * Math.pow(0.76, 2) * 0.7;
        int satWX = wxc + (int)(Math.cos(satAngle) * satDist);
        int satWZ = wzc + (int)(Math.sin(satAngle) * satDist);
        int spireR  = 6;
        int spireH  = 3 * TIER_H;  // rises above the pyramid
        int spireSX = clamp(satWX, chunkX << 4, (chunkX << 4) + 15);
        int spireSZ = clamp(satWZ, chunkZ << 4, (chunkZ << 4) + 15);
        int spireSurf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, spireSX, spireSZ);
        buildSpire(level, chunkX, chunkZ, satWX, satWZ, spireSurf + 2 * TIER_H, spireR, spireH);
    }

    private void buildSpire(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int baseY, int radius, int height) {
        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2, minBld = level.getMinBuildHeight() + 1;
        double sqO = (double) radius * radius;
        double sqI = (double)(radius - 2) * (radius - 2);
        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            double dx = wx - wxc;
            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                double h2 = dx * dx + (double)(wz - wzc) * (wz - wzc);
                if (h2 > sqO) continue;
                boolean isWall = h2 > sqI;
                for (int y = Math.max(baseY, minBld); y <= Math.min(baseY + height, maxBld); y++) {
                    int relY = y - baseY;
                    if (isWall) {
                        level.setBlock(new BlockPos(wx, y, wz),
                                (relY % 8 == 0 && h2 >= sqO * 0.88) ? dim : concrete, 2);
                    } else {
                        level.setBlock(new BlockPos(wx, y, wz),
                                Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    // =========================================================================
    // TYPE C: MULTI-RING TOWER + smaller secondary tower satellite
    // =========================================================================
    private void buildMultiRingTower(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR, long seed, int gx, int gz) {

        doMultiRing(level, chunkX, chunkZ, wxc, wzc, surfY, baseR, seed, gx, gz, false);

        // Secondary smaller tower offset ~20 blocks — creates overlapping silhouette
        double satAngle = hash01(seed, gx, gz, 11) * 2 * Math.PI;
        int satWX = wxc + (int)(Math.cos(satAngle) * 20);
        int satWZ = wzc + (int)(Math.sin(satAngle) * 20);
        int satSX = clamp(satWX, chunkX << 4, (chunkX << 4) + 15);
        int satSZ = clamp(satWZ, chunkZ << 4, (chunkZ << 4) + 15);
        int satSurf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, satSX, satSZ);
        doMultiRing(level, chunkX, chunkZ, satWX, satWZ, satSurf, baseR / 2, seed, gx + 1, gz + 1, true);
    }

    private void doMultiRing(WorldGenLevel level, int chunkX, int chunkZ,
            int wxc, int wzc, int surfY, int baseR, long seed, int gx, int gz, boolean isSat) {

        int startX = chunkX << 4, startZ = chunkZ << 4;
        int maxBld = level.getMaxBuildHeight() - 2;
        int minBld = level.getMinBuildHeight() + 1;

        int coreR  = isSat ? 8 : 12;
        int height = isSat ? 80 + (int)(hash01(seed, gx, gz, 5) * 40)
                           : 150 + (int)(hash01(seed, gx, gz, 5) * 70);
        int topY   = Math.min(surfY + height, maxBld);

        int ringIR = coreR + 4;
        int ringOR = coreR + (isSat ? 25 : 40);
        int ringH  = isSat ? 6 : 10;
        int numRings = isSat ? 3 : 4;

        double[] ringFracs = isSat ? new double[]{0.30, 0.55, 0.80}
                                   : new double[]{0.25, 0.45, 0.65, 0.82};
        int[] ringCYs = new int[numRings];
        for (int i = 0; i < numRings; i++) ringCYs[i] = surfY + (int)(height * ringFracs[i]);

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
                            // Circuit board bands on shaft exterior
                            boolean extFace = h2 >= sqCoreO * 0.88;
                            boolean circuitRow = extFace && (relY % 6 == 0);
                            if (circuitRow)         level.setBlock(new BlockPos(wx, y, wz), circuit(level, wx, y, wz), 2);
                            else if (relY % 8 == 4) level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                            else if (relY % 8 == 0 && extFace) level.setBlock(new BlockPos(wx, y, wz), dim, 2);
                            else                    level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                        } else {
                            level.setBlock(new BlockPos(wx, y, wz), air, 2);
                        }
                    }
                    for (int y = surfY - 3; y < surfY; y++) {
                        if (y >= minBld) level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                }

                // ── Rings ──
                if (h2 >= sqRingI && h2 <= sqRingO) {
                    boolean isOuterRim = (dist >= ringOR * 0.88);

                    for (int ri = 0; ri < numRings; ri++) {
                        int rBot = ringCYs[ri] - ringH / 2;
                        int rTop = Math.min(ringCYs[ri] + ringH / 2, maxBld);
                        for (int y = Math.max(rBot, minBld); y <= rTop; y++) {
                            int pos = y - rBot;
                            BlockState mat;
                            if (pos == 0 || pos == ringH)   mat = metal;
                            else if (isOuterRim)             mat = (pos % 2 == 0) ? circuit(level, wx, y, wz) : dim;
                            else                             mat = (pos == ringH / 2) ? dim : concrete;
                            level.setBlock(new BlockPos(wx, y, wz), mat, 2);
                        }
                    }

                    // ── Vertical cable columns between rings ──
                    double colR = ringIR + (ringOR - ringIR) * 0.6;
                    boolean isEWCol = Math.abs(dz) < 2.0 && Math.abs(Math.abs(dx) - colR) < 2.5;
                    boolean isNSCol = Math.abs(dx) < 2.0 && Math.abs(Math.abs(dz) - colR) < 2.5;
                    if (isEWCol || isNSCol) {
                        for (int ri = 0; ri < numRings - 1; ri++) {
                            int cBot = ringCYs[ri]     + ringH / 2 + 1;
                            int cTop = ringCYs[ri + 1] - ringH / 2 - 1;
                            for (int y = Math.max(cBot, minBld); y <= Math.min(cTop, maxBld); y++) {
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
