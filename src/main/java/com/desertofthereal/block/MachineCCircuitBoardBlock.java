package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class MachineCCircuitBoardBlock extends Block {

    public static final MapCodec<MachineCCircuitBoardBlock> CODEC =
            simpleCodec(MachineCCircuitBoardBlock::new);

    public MachineCCircuitBoardBlock(BlockBehaviour.Properties p) { super(p); }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }
}
