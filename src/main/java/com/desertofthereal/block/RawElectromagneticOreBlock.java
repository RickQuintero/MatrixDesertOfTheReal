package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class RawElectromagneticOreBlock extends Block {
    public static final MapCodec<RawElectromagneticOreBlock> CODEC = simpleCodec(RawElectromagneticOreBlock::new);
    public RawElectromagneticOreBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
