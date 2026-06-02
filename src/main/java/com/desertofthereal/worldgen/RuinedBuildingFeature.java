package com.desertofthereal.worldgen;

import com.desertofthereal.setup.Registration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places a partially ruined building shell — open-roofless walls made of
 * ruined_concrete and ruined_metal, 3–8 blocks tall, with random holes.
 */
public class RuinedBuildingFeature extends Feature<NoneFeatureConfiguration> {

    public RuinedBuildingFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        RandomSource   random = ctx.random();

        int height = 3 + random.nextInt(6);            // 3..8
        int sizeX  = 5 + random.nextInt(6);            // 5..10
        int sizeZ  = 5 + random.nextInt(6);            // 5..10
        int surfY  = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());

        BlockState concrete = Registration.RUINED_CONCRETE_BLOCK.get().defaultBlockState();
        BlockState metal    = Registration.RUINED_METAL_BLOCK.get().defaultBlockState();

        // Offset so origin is roughly center of the building
        int x0 = origin.getX() - sizeX / 2;
        int z0 = origin.getZ() - sizeZ / 2;

        for (int dy = 0; dy < height; dy++) {
            int y = surfY + dy;
            for (int dx = 0; dx <= sizeX; dx++) {
                for (int dz = 0; dz <= sizeZ; dz++) {
                    boolean onWall = (dx == 0 || dx == sizeX || dz == 0 || dz == sizeZ);
                    if (!onWall) continue;

                    // Randomly omit wall blocks to look ruined (keep ~55%)
                    if (random.nextFloat() > 0.55f) continue;

                    BlockState mat = (random.nextFloat() < 0.15f) ? metal : concrete;
                    this.setBlock(level, new BlockPos(x0 + dx, y, z0 + dz), mat);
                }
            }
        }
        return true;
    }
}
