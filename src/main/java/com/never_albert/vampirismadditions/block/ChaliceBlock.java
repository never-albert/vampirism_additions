package com.never_albert.vampirismadditions.block;

import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Decorative chalice block from Vampirism 2.0.0.
 * Right-click with blood (or in creative) to fill/toggle its blood state.
 */
public class ChaliceBlock extends Block {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Shapes.or(
        Shapes.box(0.3125D, 0.0D, 0.3125D, 0.6875D, 0.0625D, 0.6875D),
        Shapes.box(0.375D, 0.03125D, 0.375D, 0.625D, 0.09375D, 0.625D),
        Shapes.box(0.45D, 0.09375D, 0.45D, 0.55D, 0.34375D, 0.55D),
        Shapes.box(0.375D, 0.34375D, 0.375D, 0.625D, 0.40625D, 0.625D),
        Shapes.box(0.375D, 0.40625D, 0.3125D, 0.625D, 0.71875D, 0.375D),
        Shapes.box(0.375D, 0.40625D, 0.625D, 0.625D, 0.71875D, 0.6875D),
        Shapes.box(0.3125D, 0.40625D, 0.375D, 0.375D, 0.71875D, 0.625D),
        Shapes.box(0.625D, 0.40625D, 0.375D, 0.6875D, 0.71875D, 0.625D),
        Shapes.box(0.625D, 0.71875D, 0.3125D, 0.6875D, 0.78125D, 0.6875D),
        Shapes.box(0.3125D, 0.71875D, 0.3125D, 0.375D, 0.78125D, 0.6875D),
        Shapes.box(0.3875D, 0.71875D, 0.3125D, 0.6125D, 0.78125D, 0.375D),
        Shapes.box(0.3875D, 0.71875D, 0.625D, 0.6125D, 0.78125D, 0.6875D),
        Shapes.box(0.68875D, 0.40625D, 0.375D, 0.68875D, 0.7125D, 0.625D),
        Shapes.box(0.375D, 0.40625D, 0.31125D, 0.625D, 0.7125D, 0.31125D),
        Shapes.box(0.375D, 0.40625D, 0.68875D, 0.625D, 0.7125D, 0.68875D),
        Shapes.box(0.31125D, 0.40625D, 0.375D, 0.31125D, 0.7125D, 0.625D),
        Shapes.box(0.375D, 0.4375D, 0.375D, 0.625D, 0.75D, 0.625D)
    );

    public ChaliceBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FILLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return state.getValue(FILLED) && !player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.SUCCESS;
        }

        if (state.getValue(FILLED)) {
            if (player.isShiftKeyDown()) {
                level.setBlock(pos, state.setValue(FILLED, false), 3);
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 0.9F);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }

        boolean paid = player.isCreative() || VampirePlayer.getOpt(player).map(v -> v.useBlood(4, false)).orElse(false);
        if (!paid) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.chalice.no_blood"), true);
            return InteractionResult.FAIL;
        }

        level.setBlock(pos, state.setValue(FILLED, true), 3);
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 20, 0.25D, 0.3D, 0.25D, 0.05D);
        }
        return InteractionResult.CONSUME;
    }
}
