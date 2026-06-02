package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ScorchedEarthBlock extends Block {

    public static final MapCodec<ScorchedEarthBlock> CODEC =
            simpleCodec(ScorchedEarthBlock::new);

    public ScorchedEarthBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
