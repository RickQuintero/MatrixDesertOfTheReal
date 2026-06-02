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

/** Cave biome: Machine Roots — industrial caves directly below machine city. */
public class MachineRootsFeature extends Feature<NoneFeatureConfiguration> {
    public MachineRootsFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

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
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();
        BlockState lantern  = Registration.RED_MACHINE_LANTERN.get().defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                for (int y = maxY - 1; y >= minY + 1; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (!level.getBlockState(p).isAir()) continue;
                    BlockPos below = p.below(), above = p.above();

                    // Floor: ruined_concrete
                    if (!level.getBlockState(below).isAir() && rand.nextInt(3) == 0) {
                        level.setBlock(below, concrete, 2);
                        // Occasional metal bar
                        if (rand.nextInt(8) == 0) level.setBlock(below, metal, 2);
                        placed = true;
                    }
                    // Ceiling: red lanterns (dim red glow)
                    if (!level.getBlockState(above).isAir() && rand.nextInt(12) == 0) {
                        level.setBlock(above, lantern, 2);
                        placed = true;
                    }
                    // Wall ore pockets
                    if (rand.nextInt(20) == 0) {
                        level.setBlock(p.east(), Registration.RAW_ELECTROMAGNETIC_ORE.get().defaultBlockState(), 2);
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
