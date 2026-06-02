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
 * Generates large machine transmission pylons — the massive support structures
 * that carry cables and power across the wastelands.
 *
 * Uses a deterministic grid like TunnelNetworkFeature. Every SPACING chunks,
 * a pylon is placed. They vary in height (30-70 blocks) and have distinctive
 * horizontal "arm" extensions, giving the industrial transmission-tower look.
 *
 * Structure per pylon:
 *   - 3×3 base foundation (ruined_concrete)
 *   - Central 2×2 shaft (ruined_metal), tapering to 1×1 at top
 *   - Horizontal arms (3 blocks wide) at several heights
 *   - Redstone lamp at apex
 *   - Chain cables hanging from arms
 */
public class MachinePylonFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SPACING = 12;   // pylon every 12 chunks = 192 blocks
    private static final int MAX_INF = 2;

    public MachinePylonFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        for (int pylX = chunkX - MAX_INF; pylX <= chunkX + MAX_INF; pylX++) {
            if (Math.floorMod(pylX, SPACING) != 0) continue;
            for (int pylZ = chunkZ - MAX_INF; pylZ <= chunkZ + MAX_INF; pylZ++) {
                if (Math.floorMod(pylZ, SPACING) != 0) continue;

                int wxc = pylX * 16 + 8;
                int wzc = pylZ * 16 + 8;

                int height = 30 + (int)(hash01(seed, pylX, pylZ, 1) * 40);  // 30-70 blocks
                int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,
                        clamp(wxc, (chunkX << 4), (chunkX << 4) + 15),
                        clamp(wzc, (chunkZ << 4), (chunkZ << 4) + 15));

                buildPylonSlice(level, seed, chunkX, chunkZ, wxc, wzc, surfY, height);
            }
        }
        return true;
    }

    // -----------------------------------------------------------------------

    private void buildPylonSlice(WorldGenLevel level, long seed,
            int chunkX, int chunkZ, int wxc, int wzc, int surfY, int height) {

        int startX  = chunkX << 4;
        int startZ  = chunkZ << 4;
        int maxBuild = level.getMaxBuildHeight() - 2;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState chain    = Blocks.CHAIN.defaultBlockState();
        BlockState lamp     = Blocks.REDSTONE_LAMP.defaultBlockState()
                                .setValue(BlockStateProperties.LIT, true);

        int topY = Math.min(surfY + height, maxBuild);

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;
            int dx = wx - wxc;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                int dz = wz - wzc;

                int adx = Math.abs(dx);
                int adz = Math.abs(dz);

                // ---- 3×3 foundation slab ----
                if (adx <= 1 && adz <= 1) {
                    level.setBlock(new BlockPos(wx, surfY - 1, wz), concrete, 2);
                    level.setBlock(new BlockPos(wx, surfY,     wz), concrete, 2);
                }

                // ---- 2×2 shaft (solid ruined_metal) ----
                if (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1) {
                    for (int y = surfY + 1; y <= topY; y++) {
                        int relY = y - surfY;

                        // Taper to 1×1 above 80% height
                        boolean inCore = (relY < height * 0.8) || (dx == 0 && dz == 0);
                        if (!inCore) continue;

                        // Arm levels: every ~height/4 blocks, extend arms
                        int armSpacing = Math.max(8, height / 4);
                        if (relY % armSpacing == 0 && relY > 0 && relY < height - 4) {
                            // Horizontal arm: 5 blocks wide on one axis, chosen by pylon hash
                            boolean ewArm = hash01(seed, wxc, wzc + relY, 2) > 0.5;
                            if (ewArm) {
                                // E-W arm
                                if (dz == 0 && Math.abs(dx) <= 2) {
                                    level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                                    // chain hanging from arm end
                                    if (adx == 2) {
                                        for (int ch = 1; ch <= 4; ch++) {
                                            if (y - ch >= surfY) {
                                                level.setBlock(new BlockPos(wx, y - ch, wz), chain, 2);
                                            }
                                        }
                                    }
                                }
                            } else {
                                // N-S arm
                                if (dx == 0 && Math.abs(dz) <= 2) {
                                    level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                                    if (adz == 2) {
                                        for (int ch = 1; ch <= 4; ch++) {
                                            if (y - ch >= surfY) {
                                                level.setBlock(new BlockPos(wx, y - ch, wz), chain, 2);
                                            }
                                        }
                                    }
                                }
                            }
                            continue;
                        }

                        level.setBlock(new BlockPos(wx, y, wz), metal, 2);
                    }

                    // Apex lamp
                    if (dx == 0 && dz == 0) {
                        level.setBlock(new BlockPos(wx, topY + 1, wz), lamp, 2);
                        level.setBlock(new BlockPos(wx, topY + 2, wz), dim, 2);
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------

    private static double hash01(long worldSeed, int x, int z, int salt) {
        long h = worldSeed ^ ((long) x * 6364136223846793005L)
                           ^ ((long) z * 1442695040888963407L)
                           ^ ((long) salt * 2246822519L);
        h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L;
        h ^= h >>> 27; h *= 0x94d049bb133111ebL;
        h ^= h >>> 31;
        return (Math.abs(h) % 10000) / 10000.0;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
