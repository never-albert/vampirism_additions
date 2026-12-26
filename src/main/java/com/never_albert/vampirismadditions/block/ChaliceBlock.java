package com.never_albert.vampirismadditions.block;

import com.never_albert.vampirismadditions.entity.DraculaEntity;
import com.never_albert.vampirismadditions.registry.ModEntities;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Port of Vampirism 2.0.0 ChaliceBlock.
 * Fill 4 chalices with blood to summon Dracula.
 */
public class ChaliceBlock extends Block {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final int REQUIRED_CHALICES = 4;
    private static final VoxelShape SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 14.0D, 12.0D);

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
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (state.getValue(FILLED)) return InteractionResult.PASS;

        boolean paid = player.isCreative() || VampirePlayer.getOpt(player).map(v -> v.useBlood(4, false)).orElse(false);
        if (!paid) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.chalice.no_blood"), true);
            return InteractionResult.FAIL;
        }

        level.setBlock(pos, state.setValue(FILLED, true), 3);
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.7F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 20, 0.25D, 0.3D, 0.25D, 0.05D);

            int filled = countFilledChalicesNearby(serverLevel, pos, 24);
            player.displayClientMessage(
                Component.translatable("message.vampirism_additions.chalice.filled", filled, REQUIRED_CHALICES)
                    .withStyle(ChatFormatting.DARK_RED), true);

            if (filled >= REQUIRED_CHALICES) {
                List<DraculaEntity> existing = serverLevel.getEntitiesOfClass(
                    DraculaEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(64.0D));
                if (existing.isEmpty()) {
                    DraculaEntity dracula = ModEntities.DRACULA.get().create(serverLevel);
                    if (dracula != null) {
                        dracula.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 0.0F, 0.0F);
                        serverLevel.addFreshEntity(dracula);
                        serverLevel.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 0.5F);
                        serverLevel.players().forEach(p -> p.sendSystemMessage(
                            Component.translatable("message.vampirism_additions.chalice.summoned")
                                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
                    }
                }
            }
        }
        return InteractionResult.CONSUME;
    }

    private static int countFilledChalicesNearby(ServerLevel level, BlockPos center, int radius) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -8; dy <= 8; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (s.getBlock() instanceof ChaliceBlock && s.getValue(FILLED)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
