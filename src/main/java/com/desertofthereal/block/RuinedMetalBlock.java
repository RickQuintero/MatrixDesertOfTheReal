package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class RuinedMetalBlock extends Block {

    public static final MapCodec<RuinedMetalBlock> CODEC =
            simpleCodec(RuinedMetalBlock::new);

    public RuinedMetalBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
