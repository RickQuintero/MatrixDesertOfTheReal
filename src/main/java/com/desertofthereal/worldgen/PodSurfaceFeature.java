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
 * Surface decoration for the pod_farms biome.
 * Like SurfaceDecorationFeature but uses scorched_earth as the TOP block
 * (instead of ash_block) giving a browner/darker reddish appearance distinct
 * from the grey ash of ash_wastes.
 */
public class PodSurfaceFeature extends Feature<NoneFeatureConfiguration> {

    public PodSurfaceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();

        int startX = (origin.getX() >> 4) << 4;
        int startZ = (origin.getZ() >> 4) << 4;

        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        BlockState air      = Blocks.AIR.defaultBlockState();
        boolean placed = false;

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (topY <= level.getMinBuildHeight()) continue;

                BlockPos surfPos = new BlockPos(x, topY - 1, z);
                BlockState surf  = level.getBlockState(surfPos);

                if (isOrganic(surf)) {
                    this.setBlock(level, surfPos, scorched);
                    placed = true;
                    // Fill 3 blocks below with scorched earth too
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockPos below = new BlockPos(x, topY - 1 - dy, z);
                        if (isOrganic(level.getBlockState(below))) {
                            this.setBlock(level, below, scorched);
                        } else break;
                    }
                }

                // Remove vegetation
                BlockPos above = new BlockPos(x, topY, z);
                BlockState aboveState = level.getBlockState(above);
                if (aboveState.is(BlockTags.LEAVES) || aboveState.is(BlockTags.SAPLINGS)
                        || aboveState.is(BlockTags.FLOWERS) || aboveState.is(BlockTags.SMALL_FLOWERS)
                        || aboveState.getBlock() == Blocks.SHORT_GRASS
                        || aboveState.getBlock() == Blocks.TALL_GRASS
                        || aboveState.getBlock() == Blocks.DEAD_BUSH) {
                    this.setBlock(level, above, air);
                }
            }
        }
        return placed;
    }

    private static boolean isOrganic(BlockState s) {
        var b = s.getBlock();
        return b == Blocks.GRASS_BLOCK || b == Blocks.MYCELIUM || b == Blocks.PODZOL
                || b == Blocks.DIRT_PATH || b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW
                || b == Blocks.MUD || b == Blocks.GRAVEL || b == Blocks.DIRT
                || b == Blocks.COARSE_DIRT || b == Blocks.ROOTED_DIRT
                || s.is(BlockTags.SAND);
    }
}
