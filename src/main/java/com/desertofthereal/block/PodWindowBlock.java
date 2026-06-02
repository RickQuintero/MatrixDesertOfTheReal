package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class PodWindowBlock extends Block {
    public static final MapCodec<PodWindowBlock> CODEC = simpleCodec(PodWindowBlock::new);
    public PodWindowBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
