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

/** Cave biome: Lush Remnant — moss, glow_lichen, small water, spore_blossom. */
public class LushRemnantFeature extends Feature<NoneFeatureConfiguration> {
    public LushRemnantFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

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

        BlockState moss     = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState lichen   = Blocks.GLOW_LICHEN.defaultBlockState();
        BlockState clay     = Blocks.CLAY.defaultBlockState();
        BlockState water    = Blocks.WATER.defaultBlockState();
        BlockState blossom  = Blocks.SPORE_BLOSSOM.defaultBlockState();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = startX + lx, wz = startZ + lz;
                // Scan for underground air columns
                for (int y = maxY - 1; y >= minY + 2; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    if (!level.getBlockState(p).isAir()) continue;
                    BlockPos below = p.below(), above = p.above();
                    BlockState floorB = level.getBlockState(below);
                    BlockState ceilB  = level.getBlockState(above);

                    // Floor decoration
                    if (!floorB.isAir() && floorB.isSolid() && rand.nextInt(5) == 0) {
                        level.setBlock(below, moss, 2);
                        // Small water pocket
                        if (rand.nextInt(18) == 0) {
                            level.setBlock(below, clay, 2);
                            level.setBlock(p, water, 2);
                        }
                        placed = true;
                    }
                    // Ceiling decoration
                    if (!ceilB.isAir() && ceilB.isSolid() && rand.nextInt(6) == 0) {
                        level.setBlock(above, lichen, 2);
                        // Spore blossom (rare)
                        if (rand.nextInt(30) == 0) level.setBlock(p, blossom, 2);
                        placed = true;
                    }
                    break; // only process topmost air column per column
                }
            }
        }
        return placed;
    }
}
