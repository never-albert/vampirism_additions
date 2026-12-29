package com.never_albert.vampirismadditions.block;

import com.mojang.serialization.MapCodec;
import com.never_albert.vampirismadditions.blockentity.InfuserBlockEntity;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 BloodInfuserBlock (NeoForge 1.21.1).
 */
public class BloodInfuserBlock extends BaseEntityBlock {
    public static final MapCodec<BloodInfuserBlock> CODEC = simpleCodec(BloodInfuserBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final VoxelShape SHAPE = Stream.of(
        Shapes.box(0, 0.3125, 0.8125, 0.1875, 0.875, 1),
        Shapes.box(0, 0, 0, 1, 0.0625, 1),
        Shapes.box(0.0625, 0.0625, 0.0625, 0.9375, 0.125, 0.9375),
        Shapes.box(0, 0.125, 0, 1, 0.1875, 1),
        Shapes.box(0.0625, 0.1875, 0.0625, 0.9375, 0.25, 0.9375),
        Shapes.box(0, 0.25, 0, 1, 0.3125, 1),
        Shapes.box(0, 0.3125, 0.1875, 0.125, 0.5625, 0.8125),
        Shapes.box(0.1875, 0.3125, 0, 0.8125, 0.5625, 0.125),
        Shapes.box(0.875, 0.3125, 0.1875, 1, 0.5625, 0.8125),
        Shapes.box(0.1875, 0.3125, 0.875, 0.8125, 0.5625, 1),
        Shapes.box(0, 0.3125, 0, 0.1875, 0.875, 0.1875),
        Shapes.box(0.8125, 0.3125, 0, 1, 0.875, 0.1875),
        Shapes.box(0.8125, 0.3125, 0.8125, 1, 0.875, 1)
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).orElseGet(Shapes::empty);

    public BloodInfuserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new InfuserBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.BLOOD_INFUSER.get(), InfuserBlockEntity::serverTick);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.getBlockEntity(pos, ModBlockEntities.BLOOD_INFUSER.get()).ifPresent(player::openMenu);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof InfuserBlockEntity be) {
                Containers.dropContents(level, pos, be);
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }
}
