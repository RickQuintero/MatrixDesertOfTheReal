package com.desertofthereal.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public class ScorchedIronOreBlock extends Block {
    public static final MapCodec<ScorchedIronOreBlock> CODEC = simpleCodec(ScorchedIronOreBlock::new);
    public ScorchedIronOreBlock(BlockBehaviour.Properties p) { super(p); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
}
