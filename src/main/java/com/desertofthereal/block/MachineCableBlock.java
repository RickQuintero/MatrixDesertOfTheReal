package com.desertofthereal.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Machine cable — directional block with X / Y / Z axis orientations.
 * Uses BlockStateProperties.AXIS for direction; auto-orients on placement.
 * Side texture: dark steel housing with red emissive energy channel.
 * End texture: cable cross-section with concentric red glow core.
 */
public class MachineCableBlock extends Block {

    public static final MapCodec<MachineCableBlock> CODEC = simpleCodec(MachineCableBlock::new);

    public MachineCableBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.AXIS,
                net.minecraft.core.Direction.Axis.Y));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.AXIS,
                ctx.getClickedFace().getAxis());
    }
}
