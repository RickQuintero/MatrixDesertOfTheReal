package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class DimLightBlock extends Block {

    public static final MapCodec<DimLightBlock> CODEC =
            simpleCodec(DimLightBlock::new);

    public DimLightBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
