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
 * Replaces organic surface blocks (grass, dirt, sand, gravel, snow...) with
 * ash_block on top and scorched_earth below. Scans the full 16x16 chunk.
 */
public class SurfaceDecorationFeature extends Feature<NoneFeatureConfiguration> {

    public SurfaceDecorationFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin    = ctx.origin();

        int startX = (origin.getX() >> 4) << 4;
        int startZ = (origin.getZ() >> 4) << 4;

        BlockState ash      = Registration.ASH_BLOCK.get().defaultBlockState();
        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        boolean placed = false;

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (topY <= level.getMinBuildHeight()) continue;

                // Top surface block
                BlockPos surfPos = new BlockPos(x, topY - 1, z);
                BlockState surf  = level.getBlockState(surfPos);

                if (isOrganicSurface(surf)) {
                    this.setBlock(level, surfPos, ash);
                    placed = true;

                    // Replace 1-3 blocks directly below with scorched_earth
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos below = new BlockPos(x, topY - 1 - dy, z);
                        BlockState bs  = level.getBlockState(below);
                        if (isOrganicSubsurface(bs)) {
                            this.setBlock(level, below, scorched);
                        } else {
                            break;
                        }
                    }
                }

                // Kill vegetation sitting on top
                BlockPos abovePos = new BlockPos(x, topY, z);
                if (isVegetation(level.getBlockState(abovePos))) {
                    this.setBlock(level, abovePos, Blocks.AIR.defaultBlockState());
                }
            }
        }
        return placed;
    }

    private static boolean isOrganicSurface(BlockState s) {
        var b = s.getBlock();
        return b == Blocks.GRASS_BLOCK || b == Blocks.MYCELIUM || b == Blocks.PODZOL
                || b == Blocks.DIRT_PATH || b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW
                || b == Blocks.MUD || b == Blocks.GRAVEL
                || s.is(BlockTags.SAND);
    }

    private static boolean isOrganicSubsurface(BlockState s) {
        var b = s.getBlock();
        return b == Blocks.DIRT || b == Blocks.COARSE_DIRT || b == Blocks.ROOTED_DIRT
                || b == Blocks.MUD || b == Blocks.CLAY
                || s.is(BlockTags.SAND);
    }

    private static boolean isVegetation(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.SAPLINGS)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SMALL_FLOWERS)
                || s.is(BlockTags.TALL_FLOWERS)
                || s.getBlock() == Blocks.TALL_GRASS || s.getBlock() == Blocks.SHORT_GRASS
                || s.getBlock() == Blocks.FERN || s.getBlock() == Blocks.LARGE_FERN
                || s.getBlock() == Blocks.SUGAR_CANE || s.getBlock() == Blocks.DEAD_BUSH
                || s.getBlock() == Blocks.SNOW;
    }
}
