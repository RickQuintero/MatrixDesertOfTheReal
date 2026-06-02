package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class AshBlock extends FallingBlock {

    public static final MapCodec<AshBlock> CODEC = simpleCodec(AshBlock::new);

    public AshBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<AshBlock> codec() {
        return CODEC;
    }
}
