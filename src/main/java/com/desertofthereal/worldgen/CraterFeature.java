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
 * Carves a bowl-shaped crater into the surface. Radius 4–20 blocks.
 * Floor is ash_block; walls exposed are scorched_earth.
 */
public class CraterFeature extends Feature<NoneFeatureConfiguration> {

    public CraterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level  = ctx.level();
        BlockPos       origin = ctx.origin();
        var            random = ctx.random();

        int radius   = 4 + random.nextInt(17);  // 4..20
        int surfY    = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        int minBuild = level.getMinBuildHeight() + 2;

        BlockState air      = Blocks.AIR.defaultBlockState();
        BlockState ash      = Registration.ASH_BLOCK.get().defaultBlockState();
        BlockState scorched = Registration.SCORCHED_EARTH_BLOCK.get().defaultBlockState();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius) continue;

                int depth    = (int) (radius * (1.0 - dist / radius) * 0.65);
                int floorY   = Math.max(surfY - depth, minBuild);
                int worldX   = origin.getX() + dx;
                int worldZ   = origin.getZ() + dz;

                // Carve air from surface+1 down to floor+1
                for (int y = surfY + 1; y > floorY; y--) {
                    this.setBlock(level, new BlockPos(worldX, y, worldZ), air);
                }
                // Ash floor
                this.setBlock(level, new BlockPos(worldX, floorY, worldZ), ash);
                // Scorched earth base
                this.setBlock(level, new BlockPos(worldX, floorY - 1, worldZ), scorched);
            }
        }
        return true;
    }
}
