package com.never_albert.vampirismadditions.block;

import com.mojang.serialization.MapCodec;
import com.never_albert.vampirismadditions.blockentity.SilverTrapBlockEntity;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.entity.GhostEntity;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.player.vampire.actions.VampireActions;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Hunter Silver Trap (NeoForge 1.21.1).
 * Snaps shut on vampires, ghosts, and werewolves — roots them for 4 seconds,
 * grounds bat form & bat wings, deals silver damage, and applies Exposed + Garlic.
 */
public class SilverTrapBlock extends BaseEntityBlock {
    public static final MapCodec<SilverTrapBlock> CODEC = simpleCodec(SilverTrapBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty TRIGGERED = BooleanProperty.create("triggered");

    public static final int HOLD_TICKS = 80; // 4 seconds
    private static final VoxelShape OPEN_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 3.5D, 15.0D);
    private static final VoxelShape TRIGGERED_SHAPE = Block.box(1.5D, 0.0D, 1.5D, 14.5D, 7.5D, 14.5D);

    public SilverTrapBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(TRIGGERED, false));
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
        builder.add(FACING, TRIGGERED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite())
            .setValue(TRIGGERED, false);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(TRIGGERED) ? TRIGGERED_SHAPE : OPEN_SHAPE;
    }

    @Override
    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull Direction dir, @NotNull BlockState neighbor,
                                              @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
        if (dir == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new SilverTrapBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SILVER_TRAP.get(), SilverTrapBlockEntity::serverTick);
    }

    @Override
    protected void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (level.isClientSide || state.getValue(TRIGGERED)) return;
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof LivingEntity living) || !isValidTarget(living)) return;
        if (!(level.getBlockEntity(pos) instanceof SilverTrapBlockEntity be)) return;
        if (!be.canTrigger(serverLevel.getGameTime())) return;

        triggerTrap(serverLevel, pos, state, be, living);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!state.getValue(TRIGGERED)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof SilverTrapBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (be.isHolding() && !Helper.isHunter(player) && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.silver_trap.clamped")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        be.resetAndGrace(level.getGameTime() + 15L);
        level.setBlock(pos, state.setValue(TRIGGERED, false), 3);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.85F, 1.35F);
        return InteractionResult.CONSUME;
    }

    public static boolean isWerewolf(LivingEntity entity) {
        IFaction<?> faction = VampirismAPI.factionRegistry().getFaction(entity);
        if (faction != null && faction.getID() != null && faction.getID().getPath().contains("werewolf")) {
            return true;
        }
        net.minecraft.resources.ResourceLocation key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key != null
            && "werewolves".equals(key.getNamespace())
            && key.getPath().contains("werewolf")
            && !key.getPath().contains("task_master");
    }

    public static boolean isValidTarget(LivingEntity entity) {
        if (!entity.isAlive()) return false;
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (Helper.isVampire(entity)) return true;
        if (entity instanceof GhostEntity) return true;
        return isWerewolf(entity);
    }

    private static void triggerTrap(ServerLevel level, BlockPos pos, BlockState state, SilverTrapBlockEntity be, LivingEntity target) {
        level.setBlock(pos, state.setValue(TRIGGERED, true), 3);
        be.startHold(target.getUUID(), HOLD_TICKS);

        target.hurt(level.damageSources().magic(), 4.0F);
        target.addEffect(new MobEffectInstance(ModEffects.EXPOSED, 100, 0));
        if (isWerewolf(target)) {
            net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                .getHolder(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("werewolves", "silver"))
                .ifPresent(silver -> target.addEffect(new MobEffectInstance(silver, 100, 0)));
        } else {
            target.addEffect(new MobEffectInstance(de.teamlapen.vampirism.core.ModEffects.GARLIC, 100, 0));
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HOLD_TICKS, 6, false, false, true));

        groundAndClampTarget(target, pos);

        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.1F, 1.55F);
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.32F, 1.85F);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5D, pos.getY() + 0.35D, pos.getZ() + 0.5D, 14, 0.25D, 0.2D, 0.25D, 0.12D);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 10, 0.25D, 0.25D, 0.25D, 0.08D);

        if (target instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("message.vampirism_additions.silver_trap.snared")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        }
    }

    public static void groundAndClampTarget(LivingEntity target, BlockPos pos) {
        if (target instanceof Player player) {
            VampirePlayer.getOpt(player).ifPresent(vp -> {
                if (vp.getActionHandler().isActionActive(VampireActions.BAT.get())) {
                    vp.getActionHandler().deactivateAction(VampireActions.BAT.get());
                }
            });
            BatWingsData wings = ModAttachments.getBatWings(player);
            if (wings.getWingsState() != BatWingsData.WingsState.CLOSED || wings.isWingsRebornFlying()) {
                wings.closeWings(player, true);
                if (player.isFallFlying()) {
                    player.stopFallFlying();
                }
                if (player instanceof ServerPlayer sp) {
                    ModNetwork.syncToTrackingAndSelf(sp);
                }
            } else if (player.isFallFlying()) {
                player.stopFallFlying();
            }
        }
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.05D;
        double cz = pos.getZ() + 0.5D;
        Vec3 diff = new Vec3(cx - target.getX(), 0.0D, cz - target.getZ());
        if (diff.lengthSqr() > 0.09D) {
            target.teleportTo(cx, Math.min(target.getY(), cy + 0.25D), cz);
        }
        Vec3 vel = target.getDeltaMovement();
        target.setDeltaMovement(0.0D, Math.min(vel.y, -0.08D), 0.0D);
        target.hurtMarked = true;
    }
}
