package com.never_albert.vampirismadditions.block;

import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Vampirism 2.0.0 VelmorraAltarBlock.
 * Insert Seeking, Passage, and Anchoring ritual knives (draws blood), then activate to open the Velmorra portal.
 */
public class VelmorraAltarBlock extends Block {
    public static final BooleanProperty HAS_BLOOD = BooleanProperty.create("has_blood");
    public static final BooleanProperty SEEKING_KNIFE = BooleanProperty.create("seeking_knife");
    public static final BooleanProperty PASSAGE_KNIFE = BooleanProperty.create("passage_knife");
    public static final BooleanProperty ANCHORING_KNIFE = BooleanProperty.create("anchoring_knife");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    private static final VoxelShape SHAPE = Shapes.or(
        Shapes.box(0, 0, 0, 1, 0.1875, 1),
        Shapes.box(0.1875, 0.1875, 0.1875, 0.8125, 0.375, 0.8125),
        Shapes.box(0, 0.375, 0, 1, 1, 1)
    );

    public VelmorraAltarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(HAS_BLOOD, false)
            .setValue(SEEKING_KNIFE, false)
            .setValue(PASSAGE_KNIFE, false)
            .setValue(ANCHORING_KNIFE, false)
            .setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_BLOOD, SEEKING_KNIFE, PASSAGE_KNIFE, ANCHORING_KNIFE, OPEN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);

        // Try inserting one of the 3 ritual knives
        BooleanProperty targetProp = null;
        if (stack.is(ModItems.RITUAL_KNIFE_SEEKING.get()) && !state.getValue(SEEKING_KNIFE)) {
            targetProp = SEEKING_KNIFE;
        } else if (stack.is(ModItems.RITUAL_KNIFE_PASSAGE.get()) && !state.getValue(PASSAGE_KNIFE)) {
            targetProp = PASSAGE_KNIFE;
        } else if (stack.is(ModItems.RITUAL_KNIFE_ANCHORING.get()) && !state.getValue(ANCHORING_KNIFE)) {
            targetProp = ANCHORING_KNIFE;
        }

        if (targetProp != null) {
            if (!player.isCreative()) {
                stack.shrink(1);
                VampirePlayer.getOpt(player).ifPresent(v -> v.useBlood(2, true));
                player.hurt(level.damageSources().magic(), 2.0F);
            }
            BlockState updated = state.setValue(targetProp, true).setValue(HAS_BLOOD, true);
            level.setBlock(pos, updated, 3);
            level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.85F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 18, 0.3D, 0.2D, 0.3D, 0.05D);
            }
            return InteractionResult.CONSUME;
        }

        // All 3 knives inserted -> open portal
        boolean ready = state.getValue(SEEKING_KNIFE) && state.getValue(PASSAGE_KNIFE) && state.getValue(ANCHORING_KNIFE);
        if (ready && !state.getValue(OPEN)) {
            BlockPos portalBase = pos.offset(0, 0, -3);
            buildAndOpenPortal(level, portalBase);
            level.setBlock(pos, state.setValue(OPEN, true), 3);
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.9F, 0.7F);
            player.displayClientMessage(
                Component.translatable("message.vampirism_additions.velmorra_altar.opened")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
            return InteractionResult.CONSUME;
        }

        if (!ready) {
            int count = (state.getValue(SEEKING_KNIFE) ? 1 : 0)
                + (state.getValue(PASSAGE_KNIFE) ? 1 : 0)
                + (state.getValue(ANCHORING_KNIFE) ? 1 : 0);
            player.displayClientMessage(
                Component.translatable("message.vampirism_additions.velmorra_altar.need_knives", count, 3), true);
        }
        return InteractionResult.CONSUME;
    }

    private static void buildAndOpenPortal(Level level, BlockPos base) {
        for (int x = -2; x <= 2; x++) {
            level.setBlockAndUpdate(base.offset(x, 0, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(base.offset(x, 5, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        for (int y = 1; y <= 4; y++) {
            level.setBlockAndUpdate(base.offset(-2, y, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(base.offset(2, y, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            for (int x = -1; x <= 1; x++) {
                level.setBlockAndUpdate(base.offset(x, y, 0), ModBlocks.VELMORRA_PORTAL.get().defaultBlockState());
            }
        }
    }
}
