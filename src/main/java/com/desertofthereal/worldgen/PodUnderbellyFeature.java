package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Cave biome: Pod Underbelly — organic caves below pod fields. */
public class PodUnderbellyFeature extends Feature<NoneFeatureConfiguration> {
    public PodUnderbellyFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        RandomSource   rand  = ctx.random();
        int startX = (origin.getX() >> 4) << 4;
        int startZ = (origin.getZ() >> 4) << 4;
        int minY   = level.getMinBuildHeight() + 1;
        int maxY   = level.getMaxBuildHeight() - 1;
        boolean placed = false;

        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        BlockState moss     = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState fluid    = Registration.NUTRIENT_FLUID.get().defaultBlockState();
        BlockState casing   = Registration.POD_CASING.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                for (int y = maxY - 1; y >= minY + 1; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (!level.getBlockState(p).isAir()) continue;
                    BlockPos below = p.below();

                    if (!level.getBlockState(below).isAir()) {
                        // Floor: scorched earth with moss patches and nutrient pools
                        if (rand.nextInt(4) == 0) {
                            level.setBlock(below, rand.nextInt(5) == 0 ? moss : scorched, 2);
                            if (rand.nextInt(15) == 0) level.setBlock(p, fluid, 2);
                            placed = true;
                        }
                    }
                    // Pod tower root pillars descending from ceiling
                    BlockPos above = p.above();
                    if (!level.getBlockState(above).isAir() && rand.nextInt(30) == 0) {
                        level.setBlock(above, casing, 2);
                        level.setBlock(p, casing, 2); // 2-tall root nub
                        // Crystal ore in walls
                    }
                    if (rand.nextInt(18) == 0) {
                        level.setBlock(p.west(), Registration.CONDUCTIVE_CRYSTAL_ORE.get().defaultBlockState(), 2);
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
