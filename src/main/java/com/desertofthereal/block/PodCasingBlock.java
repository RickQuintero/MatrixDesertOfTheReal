package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class PodCasingBlock extends Block {
    public static final MapCodec<PodCasingBlock> CODEC = simpleCodec(PodCasingBlock::new);
    public PodCasingBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
