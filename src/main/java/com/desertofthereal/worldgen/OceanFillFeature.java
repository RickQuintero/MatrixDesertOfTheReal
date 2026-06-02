package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Runs at RAW_GENERATION (step 0) before all other features.
 *
 * For every column in the chunk:
 *   1. If there is fluid (water/lava) on the surface, replace all fluid blocks
 *      from ocean floor up to surface with scorched_earth. This turns oceans
 *      into solid industrial ground.
 *   2. Also fills isolated air pockets directly below the surface (thin bridges,
 *      overhangs) so that no structure can float over an empty gap.
 *
 * This single feature eliminates the floating-over-water problem and makes
 * the entire dimension feel like a continuous solid wasteland.
 */
public class OceanFillFeature extends Feature<NoneFeatureConfiguration> {

    public OceanFillFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();

        int startX   = (origin.getX() >> 4) << 4;
        int startZ   = (origin.getZ() >> 4) << 4;
        int minBuild = level.getMinBuildHeight();

        BlockState ground = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();
        boolean changed = false;

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                // WORLD_SURFACE_WG includes fluid surfaces; OCEAN_FLOOR_WG stops at solid terrain
                int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                int floorY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);

                if (surfY > floorY) {
                    // Water/lava column: fill everything from floor to surface with ground
                    for (int y = floorY; y < surfY; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState bs = level.getBlockState(pos);
                        if (bs.is(Blocks.WATER) || bs.is(Blocks.LAVA) || bs.is(Blocks.KELP)
                                || bs.is(Blocks.KELP_PLANT) || bs.is(Blocks.SEAGRASS)
                                || bs.is(Blocks.TALL_SEAGRASS)) {
                            level.setBlock(pos, ground, 2);
                            changed = true;
                        }
                    }
                    // Replace the surface fluid block too
                    BlockPos topPos = new BlockPos(x, surfY - 1, z);
                    if (level.getBlockState(topPos).is(Blocks.WATER)
                     || level.getBlockState(topPos).is(Blocks.LAVA)) {
                        level.setBlock(topPos, ground, 2);
                        changed = true;
                    }
                }

                // Fill shallow sub-surface air gaps (prevents floating structures)
                // Scan the first 8 blocks below the solid surface
                int solidY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                for (int y = solidY; y >= Math.max(solidY - 8, minBuild); y--) {
                    BlockState bs = level.getBlockState(new BlockPos(x, y, z));
                    if (bs.isAir()) {
                        level.setBlock(new BlockPos(x, y, z), ground, 2);
                        changed = true;
                    } else {
                        break;
                    }
                }
            }
        }
        return changed;
    }
}
