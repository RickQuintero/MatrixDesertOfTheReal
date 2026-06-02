package com.desertofthereal.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Cave biome: Deep Dark Remnant — sculk floor/walls, sculk catalyst clusters. */
public class DeepDarkRemnantFeature extends Feature<NoneFeatureConfiguration> {
    public DeepDarkRemnantFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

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

        BlockState sculk    = Blocks.SCULK.defaultBlockState();
        BlockState catalyst = Blocks.SCULK_CATALYST.defaultBlockState();
        BlockState sensor   = Blocks.SCULK_SENSOR.defaultBlockState();
        BlockState vein     = Blocks.SCULK_VEIN.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                for (int y = maxY - 1; y >= minY + 1; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (!level.getBlockState(p).isAir()) continue;
                    BlockPos below = p.below();
                    BlockState floorB = level.getBlockState(below);

                    if (!floorB.isAir() && floorB.isSolid()) {
                        if (rand.nextInt(4) == 0) {
                            level.setBlock(below, sculk, 2);
                            // Occasional sculk sensor on top
                            if (rand.nextInt(10) == 0) level.setBlock(p, sensor, 2);
                            // Rare sculk catalyst cluster
                            if (rand.nextInt(25) == 0) level.setBlock(below, catalyst, 2);
                            placed = true;
                        }
                        // Sculk vein on walls
                        for (BlockPos neighbour : new BlockPos[]{ p.north(), p.south(), p.east(), p.west() }) {
                            if (!level.getBlockState(neighbour).isAir() && rand.nextInt(8) == 0) {
                                level.setBlock(p, vein, 2);
                            }
                        }
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
