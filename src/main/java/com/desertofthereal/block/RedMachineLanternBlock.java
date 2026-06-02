package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * A dim red atmospheric light source used throughout the Matrix dimension.
 * Light level 6 — atmospheric, not decorative. Lower than a redstone lamp.
 * Provides the characteristic "machine red glow" in tunnels and pod towers.
 */
public class RedMachineLanternBlock extends Block {

    public static final MapCodec<RedMachineLanternBlock> CODEC =
            simpleCodec(RedMachineLanternBlock::new);

    public RedMachineLanternBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
