package com.never_albert.vampirismadditions.block;

import com.mojang.serialization.MapCodec;
import com.never_albert.vampirismadditions.blockentity.SealedChestBlockEntity;
import com.never_albert.vampirismadditions.rift.BloodRiftManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Sealed Chest block guarding a fallen Crimson Shard (NeoForge 1.21.1).
 * Unbreakable and locked while any Blood Rift guardians remain alive.
 */
public class SealedChestBlock extends BaseEntityBlock {
    public static final MapCodec<SealedChestBlock> CODEC = simpleCodec(SealedChestBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");

    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 14.0D, 15.0D);
    private static final DustParticleOptions SEAL_DUST = new DustParticleOptions(new Vector3f(0.9F, 0.08F, 0.2F), 1.0F);

    public SealedChestBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(SEALED, true));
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
        builder.add(FACING, SEALED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite())
            .setValue(SEALED, false);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected float getDestroyProgress(@NotNull BlockState state, @NotNull Player player, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        if (state.getValue(SEALED) && !player.getAbilities().instabuild) {
            return 0.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new SealedChestBlockEntity(pos, state);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof SealedChestBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (be.getRiftId() != null && BloodRiftManager.isExpired(serverLevel, be.getRiftId())) {
            level.removeBlock(pos, false);
            return InteractionResult.CONSUME;
        }
        if (state.getValue(SEALED)) {
            int remaining = be.getRiftId() != null
                ? BloodRiftManager.refreshAndCountGuardians(serverLevel, be.getRiftId(), pos)
                : 0;
            if (remaining > 0) {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.sealed_chest.locked", remaining)
                    .withStyle(ChatFormatting.DARK_RED), true);
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 0.85F);
                return InteractionResult.CONSUME;
            }
            // All guardians already gone — unlock right now
            level.setBlock(pos, state.setValue(SEALED, false), 3);
        }
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8F, 0.9F);
        sp.openMenu(be);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (!state.getValue(SEALED) && level.getBlockEntity(pos) instanceof SealedChestBlockEntity be) {
                Containers.dropContents(level, pos, be);
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    public void animateTick(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (state.getValue(SEALED) && random.nextInt(2) == 0) {
            double x = pos.getX() + 0.1D + random.nextDouble() * 0.8D;
            double y = pos.getY() + 0.2D + random.nextDouble() * 0.8D;
            double z = pos.getZ() + 0.1D + random.nextDouble() * 0.8D;
            level.addParticle(SEAL_DUST, x, y, z, 0.0D, 0.03D, 0.0D);
        }
    }
}
