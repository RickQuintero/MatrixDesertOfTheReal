package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class NutrientFluidBlock extends Block {
    public static final MapCodec<NutrientFluidBlock> CODEC = simpleCodec(NutrientFluidBlock::new);
    public NutrientFluidBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
