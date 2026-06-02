package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class ConductiveCrystalOreBlock extends Block {
    public static final MapCodec<ConductiveCrystalOreBlock> CODEC = simpleCodec(ConductiveCrystalOreBlock::new);
    public ConductiveCrystalOreBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
