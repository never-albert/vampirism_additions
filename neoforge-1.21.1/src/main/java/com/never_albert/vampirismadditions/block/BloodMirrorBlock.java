package com.never_albert.vampirismadditions.block;

import com.mojang.serialization.MapCodec;
import com.never_albert.vampirismadditions.blockentity.BloodMirrorBlockEntity;
import com.never_albert.vampirismadditions.item.BloodMirrorItem;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gothic 3-block-tall Blood Mirror portal block (NeoForge 1.21.1).
 * Pairs two mirrors (Gold or Dark Wood) for instant owner & same-Heritage teleportation.
 */
public class BloodMirrorBlock extends BaseEntityBlock {
    public enum MirrorPart implements StringRepresentable {
        BOTTOM("bottom"),
        MIDDLE("middle"),
        TOP("top");

        private final String name;

        MirrorPart(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.name;
        }
    }

    public static final MapCodec<BloodMirrorBlock> CODEC = simpleCodec(BloodMirrorBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<MirrorPart> PART = EnumProperty.create("part", MirrorPart.class);
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");

    private static final VoxelShape SHAPE_NS = Block.box(1.2D, 0.0D, 5.2D, 14.8D, 16.0D, 10.8D);
    private static final VoxelShape SHAPE_EW = Block.box(5.2D, 0.0D, 1.2D, 10.8D, 16.0D, 14.8D);
    private static final DustParticleOptions CRIMSON_DUST = new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.18F), 1.2F);
    private static final int BLOOD_COST = 2;
    private static final long TELEPORT_COOLDOWN_TICKS = 60L;
    private static final long PENDING_LINK_EXPIRE_MS = 5L * 60L * 1000L;

    public record MirrorRef(BlockPos pos, ResourceKey<Level> dim) {}
    private record PendingLink(MirrorRef ref, long createdAtMs) {}

    private static final Map<UUID, PendingLink> PENDING_LINKS = new HashMap<>();
    private static final Map<UUID, Long> LAST_TELEPORT_TICK = new HashMap<>();

    public BloodMirrorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(PART, MirrorPart.BOTTOM)
            .setValue(LINKED, false));
    }

    public static BlockPos getBasePos(BlockPos pos, BlockState state) {
        return switch (state.getValue(PART)) {
            case MIDDLE -> pos.below(1);
            case TOP -> pos.below(2);
            default -> pos;
        };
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
        builder.add(FACING, PART, LINKED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 2
            && level.getBlockState(pos.above(1)).canBeReplaced(context)
            && level.getBlockState(pos.above(2)).canBeReplaced(context)) {
            return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(PART, MirrorPart.BOTTOM)
                .setValue(LINKED, false);
        }
        return null;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        level.setBlock(pos.above(2), state.setValue(PART, MirrorPart.TOP), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos.above(1), state.setValue(PART, MirrorPart.MIDDLE), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.blockUpdated(pos.above(1), this);
        level.blockUpdated(pos.above(2), this);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BloodMirrorBlockEntity be) {
            if (placer instanceof ServerPlayer sp) {
                be.setOwner(sp.getUUID(), sp.getGameProfile().getName());
                MirrorRef bound = BloodMirrorItem.getBoundTarget(stack);
                if (bound != null) {
                    if (tryLinkPair(serverLevel.getServer(), bound, new MirrorRef(pos, level.dimension()), sp)) {
                        sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.linked")
                            .withStyle(ChatFormatting.DARK_RED), true);
                        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 0.8F, 1.2F);
                    }
                }
            }
        }
    }

    @Override
    protected @NotNull BlockState updateShape(BlockState state, @NotNull Direction facing, @NotNull BlockState facingState, @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos facingPos) {
        MirrorPart part = state.getValue(PART);
        if (facing == Direction.UP && (part == MirrorPart.BOTTOM || part == MirrorPart.MIDDLE)) {
            MirrorPart expected = part == MirrorPart.BOTTOM ? MirrorPart.MIDDLE : MirrorPart.TOP;
            if (!facingState.is(this) || facingState.getValue(PART) != expected) {
                return Blocks.AIR.defaultBlockState();
            }
        } else if (facing == Direction.DOWN && (part == MirrorPart.MIDDLE || part == MirrorPart.TOP)) {
            MirrorPart expected = part == MirrorPart.MIDDLE ? MirrorPart.BOTTOM : MirrorPart.MIDDLE;
            if (!facingState.is(this) || facingState.getValue(PART) != expected) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, facing, facingState, level, pos, facingPos);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide) {
            BlockPos basePos = getBasePos(pos, state);
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(basePos) instanceof BloodMirrorBlockEntity be && be.isLinked()) {
                unlinkPartner(serverLevel.getServer(), be);
            }
            if (player.isCreative() && state.getValue(PART) != MirrorPart.BOTTOM) {
                BlockState baseState = level.getBlockState(basePos);
                if (baseState.is(this) && baseState.getValue(PART) == MirrorPart.BOTTOM) {
                    level.setBlock(basePos, Blocks.AIR.defaultBlockState(), 35);
                    level.levelEvent(player, 2001, basePos, Block.getId(baseState));
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && state.getValue(PART) == MirrorPart.BOTTOM) {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BloodMirrorBlockEntity be && be.isLinked()) {
                unlinkPartner(serverLevel.getServer(), be);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction dir = state.getValue(FACING);
        return (dir == Direction.EAST || dir == Direction.WEST) ? SHAPE_EW : SHAPE_NS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return state.getValue(PART) == MirrorPart.BOTTOM ? new BloodMirrorBlockEntity(pos, state) : null;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!(stack.getItem() instanceof BloodMirrorItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        BlockPos basePos = getBasePos(pos, state);
        if (player instanceof ServerPlayer sp && level.getBlockEntity(basePos) instanceof BloodMirrorBlockEntity be) {
            if (!be.isOwner(sp)) {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.not_owner")
                    .withStyle(ChatFormatting.RED), true);
                return ItemInteractionResult.CONSUME;
            }
            BloodMirrorItem.setBoundTarget(stack, basePos, level.dimension());
            sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.item_bound")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            level.playSound(null, basePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.85F);
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos basePos = getBasePos(pos, state);
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(basePos) instanceof BloodMirrorBlockEntity be)) {
            return InteractionResult.PASS;
        }

        if (sp.isShiftKeyDown()) {
            if (!be.isOwner(sp)) {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.not_owner")
                    .withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            MirrorRef currentRef = new MirrorRef(basePos, level.dimension());
            PendingLink pending = PENDING_LINKS.get(sp.getUUID());
            long now = System.currentTimeMillis();
            if (pending == null || now - pending.createdAtMs() > PENDING_LINK_EXPIRE_MS) {
                PENDING_LINKS.put(sp.getUUID(), new PendingLink(currentRef, now));
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.link_started")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                level.playSound(null, basePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 0.9F);
                return InteractionResult.CONSUME;
            }
            PENDING_LINKS.remove(sp.getUUID());
            if (pending.ref().equals(currentRef)) {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.link_cancelled")
                    .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (tryLinkPair(serverLevel.getServer(), pending.ref(), currentRef, sp)) {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.linked")
                    .withStyle(ChatFormatting.DARK_RED), true);
                level.playSound(null, basePos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.missing_target")
                    .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.CONSUME;
        }

        if (!be.canUse(sp)) {
            sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.denied")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), true);
            return InteractionResult.CONSUME;
        }
        if (!be.isLinked() || be.getLinkedPos() == null || be.getLinkedDim() == null) {
            sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.not_linked")
                .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }

        long gameTime = serverLevel.getGameTime();
        Long lastTick = LAST_TELEPORT_TICK.get(sp.getUUID());
        if (lastTick != null && gameTime - lastTick < TELEPORT_COOLDOWN_TICKS) {
            return InteractionResult.CONSUME;
        }

        ServerLevel targetLevel = serverLevel.getServer().getLevel(be.getLinkedDim());
        BlockPos targetPos = be.getLinkedPos();
        if (targetLevel == null || !(targetLevel.getBlockState(targetPos).getBlock() instanceof BloodMirrorBlock)) {
            be.clearLink();
            sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.missing_target")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (com.never_albert.vampirismadditions.castle.CastleBarrierManager.isBlockBlocked(targetLevel, sp, targetPos)) {
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.notifyBlocked(sp);
            return InteractionResult.CONSUME;
        }

        if (!sp.getAbilities().instabuild) {
            var vpOpt = VampirePlayer.getOpt(sp);
            if (vpOpt.isPresent() && vpOpt.get().getLevel() > 0) {
                if (!vpOpt.get().useBlood(BLOOD_COST, true)) {
                    sp.displayClientMessage(Component.translatable("message.vampirism_additions.blood_mirror.no_blood")
                        .withStyle(ChatFormatting.DARK_RED), true);
                    return InteractionResult.CONSUME;
                }
            }
        }

        BlockState targetState = targetLevel.getBlockState(targetPos);
        Direction exitFacing = targetState.getValue(FACING);
        double destX = targetPos.getX() + 0.5D + exitFacing.getStepX() * 0.85D;
        double destY = targetPos.getY() + 0.05D;
        double destZ = targetPos.getZ() + 0.5D + exitFacing.getStepZ() * 0.85D;
        float exitYaw = exitFacing.toYRot();

        spawnPortalBurst(serverLevel, basePos);
        serverLevel.playSound(null, basePos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 0.7F);

        LAST_TELEPORT_TICK.put(sp.getUUID(), gameTime);
        sp.teleportTo(targetLevel, destX, destY, destZ, exitYaw, 0.0F);
        sp.resetFallDistance();

        spawnPortalBurst(targetLevel, targetPos);
        targetLevel.playSound(null, targetPos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 0.75F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (state.getValue(PART) != MirrorPart.BOTTOM || !state.getValue(LINKED)) return;
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.25D + random.nextDouble() * 0.5D;
            double y = pos.getY() + 0.4D + random.nextDouble() * 2.2D;
            double z = pos.getZ() + 0.25D + random.nextDouble() * 0.5D;
            level.addParticle(CRIMSON_DUST, x, y, z, 0.0D, 0.02D, 0.0D);
        }
    }

    private static void spawnPortalBurst(ServerLevel level, BlockPos basePos) {
        level.sendParticles(CRIMSON_DUST,
            basePos.getX() + 0.5D, basePos.getY() + 1.4D, basePos.getZ() + 0.5D,
            32, 0.35D, 1.0D, 0.35D, 0.03D);
    }

    private static boolean tryLinkPair(MinecraftServer server, MirrorRef a, MirrorRef b, ServerPlayer actor) {
        if (a.equals(b)) return false;
        ServerLevel levelA = server.getLevel(a.dim());
        ServerLevel levelB = server.getLevel(b.dim());
        if (levelA == null || levelB == null) return false;
        if (!(levelA.getBlockEntity(a.pos()) instanceof BloodMirrorBlockEntity beA)) return false;
        if (!(levelB.getBlockEntity(b.pos()) instanceof BloodMirrorBlockEntity beB)) return false;
        if (!beA.isOwner(actor) || !beB.isOwner(actor)) return false;

        if (beA.isLinked()) unlinkPartner(server, beA);
        if (beB.isLinked()) unlinkPartner(server, beB);

        beA.setLink(b.pos(), b.dim());
        beB.setLink(a.pos(), a.dim());
        return true;
    }

    private static void unlinkPartner(MinecraftServer server, BloodMirrorBlockEntity be) {
        BlockPos partnerPos = be.getLinkedPos();
        ResourceKey<Level> partnerDim = be.getLinkedDim();
        if (partnerPos == null || partnerDim == null) return;
        ServerLevel partnerLevel = server.getLevel(partnerDim);
        if (partnerLevel != null && partnerLevel.isLoaded(partnerPos)
            && partnerLevel.getBlockEntity(partnerPos) instanceof BloodMirrorBlockEntity partnerBe) {
            if (be.getBlockPos().equals(partnerBe.getLinkedPos())
                && be.getLevel() != null
                && be.getLevel().dimension().equals(partnerBe.getLinkedDim())) {
                partnerBe.clearLink();
            }
        }
    }

    public static void updateLinkedState(Level level, BlockPos basePos, boolean linked) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = basePos.above(dy);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof BloodMirrorBlock && s.getValue(LINKED) != linked) {
                level.setBlock(p, s.setValue(LINKED, linked), 3);
            }
        }
    }
}
