package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Cave biome: Void Deep — near-empty deepest layer. Rare dim_light only. */
public class VoidDeepFeature extends Feature<NoneFeatureConfiguration> {
    public VoidDeepFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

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

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState dim      = Registration.DIM_LIGHT_BLOCK.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                for (int y = maxY - 1; y >= minY + 1; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (!level.getBlockState(p).isAir()) continue;

                    // Very rare single dim_light on ceiling (1 in 120 air blocks)
                    BlockPos above = p.above();
                    if (!level.getBlockState(above).isAir() && rand.nextInt(120) == 0) {
                        level.setBlock(above, dim, 2);
                        placed = true;
                    }
                    // Cracked concrete walls (1 in 40)
                    if (!level.getBlockState(p.north()).isAir() && rand.nextInt(40) == 0) {
                        // crack exposed — just leave existing block
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
