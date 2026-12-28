package com.never_albert.vampirismadditions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Backport of Vampirism 2.0 Gothic Tombstones (short, medium, cross) — Forge 1.20.1.
 */
public class TombstoneBlock extends HorizontalDirectionalBlock {
    private final VoxelShape shapeNS;
    private final VoxelShape shapeEW;

    public TombstoneBlock(Properties properties, double height) {
        super(properties);
        this.shapeNS = Block.box(2.0D, 0.0D, 5.0D, 14.0D, height, 11.0D);
        this.shapeEW = Block.box(5.0D, 0.0D, 2.0D, 11.0D, height, 14.0D);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction dir = state.getValue(FACING);
        return (dir == Direction.EAST || dir == Direction.WEST) ? this.shapeEW : this.shapeNS;
    }
}
