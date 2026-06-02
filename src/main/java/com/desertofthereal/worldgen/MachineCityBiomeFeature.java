package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Runs at RAW_GENERATION (step 0) for the machine_city biome.
 *
 * Transforms natural terrain into a machine megastructure platform:
 *
 *   1. Kill all surface vegetation (grass, flowers, trees).
 *   2. Replace top 3 surface blocks with machine_concrete platform.
 *   3. Lay a dense cable grid (2-wide metal bundles every 6 world-blocks)
 *      running E-W and N-S across the surface.
 *   4. Place cable junction boxes where grid lines cross.
 *   5. Add occasional machine vents/detail blocks on the platform surface.
 *
 * This runs BEFORE MachineCityFeature (step 9), so by the time the large
 * structures generate, the ground has already been converted into a
 * continuous industrial floor.
 */
public class MachineCityBiomeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int CABLE_SPACING = 6;   // cable bundle every 6 world blocks

    public MachineCityBiomeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        long           seed   = level.getSeed();

        int startX = (origin.getX() >> 4) << 4;
        int startZ = (origin.getZ() >> 4) << 4;
        int minY   = level.getMinBuildHeight() + 1;
        int maxY   = level.getMaxBuildHeight() - 1;

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            int wx = startX + lx;

            for (int lz = 0; lz < 16; lz++) {
                int wz = startZ + lz;
                int surfY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
                if (surfY <= minY || surfY >= maxY) continue;

                // ---- Kill surface vegetation (up to 5 blocks above surface) ----
                for (int dy = 1; dy <= 5; dy++) {
                    BlockPos above = new BlockPos(wx, surfY + dy, wz);
                    BlockState bs  = level.getBlockState(above);
                    if (bs.isAir()) break;
                    if (bs.is(BlockTags.LEAVES) || bs.is(BlockTags.LOGS)
                            || bs.is(BlockTags.SAPLINGS) || bs.is(BlockTags.FLOWERS)
                            || bs.is(BlockTags.SMALL_FLOWERS)
                            || bs.getBlock() == Blocks.SHORT_GRASS
                            || bs.getBlock() == Blocks.TALL_GRASS
                            || bs.getBlock() == Blocks.DEAD_BUSH) {
                        level.setBlock(above, air, 2);
                    }
                }

                // ---- Machine platform (replace top 3 surface blocks) ----
                for (int dy = 0; dy <= 2; dy++) {
                    int y = surfY - dy;
                    if (y >= minY) {
                        level.setBlock(new BlockPos(wx, y, wz), concrete, 2);
                    }
                }

                // ---- Cable grid on top of platform ----
                boolean inEWCable = (wz % CABLE_SPACING == 0 || wz % CABLE_SPACING == 1);
                boolean inNSCable = (wx % CABLE_SPACING == 0 || wx % CABLE_SPACING == 1);

                if (inEWCable || inNSCable) {
                    // Cable bundle: 2 blocks tall on the platform surface
                    for (int dy = 1; dy <= 2; dy++) {
                        level.setBlock(new BlockPos(wx, surfY + dy, wz), metal, 2);
                    }

                    // Junction box at E-W × N-S crossing
                    if (inEWCable && inNSCable) {
                        // Raise junction 1 extra block with a lantern
                        level.setBlock(new BlockPos(wx, surfY + 3, wz), concrete, 2);
                        if (wx % CABLE_SPACING == 0 && wz % CABLE_SPACING == 0) {
                            level.setBlock(new BlockPos(wx, surfY + 4, wz), lantern, 2);
                        }
                    }
                } else {
                    // Open platform: occasional machine vent detail
                    long h = seed ^ ((long) wx * 6364136223846793005L)
                                   ^ ((long) wz * 1442695040888963407L);
                    h ^= h >>> 30; h *= 0xbf58476d1ce4e5b9L; h ^= h >>> 31;
                    int rnd = (int)(Math.abs(h) % 100);
                    if (rnd < 3) {
                        // Occasional dim light node on the platform
                        level.setBlock(new BlockPos(wx, surfY + 1, wz), dim, 2);
                    }
                }
            }
        }
        return true;
    }
}
