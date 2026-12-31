package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.sit.IInjectionChairBridge;
import com.never_albert.vampirismadditions.sit.ISittableBlock;
import com.never_albert.vampirismadditions.sit.SitEntity;
import com.never_albert.vampirismadditions.sit.SitUtil;
import de.teamlapen.lib.lib.util.UtilLib;
import de.teamlapen.vampirism.blocks.MedChairBlock;
import de.teamlapen.vampirism.blocks.VampirismHorizontalBlock;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.core.ModStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/**
 * 1:1 backport of Vampirism 2.0 InjectionChairBlock onto Vampirism's MedChairBlock (Forge 1.20.1):
 * - Vertical 2-block-tall wooden/leather chair with new 3D model & hitboxes
 * - Right-click with empty hand to sit in the chair
 * - Use Garlic / Sanguinare injections directly on the chair OR while seated
 */
@Mixin(value = MedChairBlock.class, remap = false)
public abstract class MedChairBlockMixin extends VampirismHorizontalBlock implements ISittableBlock, IInjectionChairBridge {
    @Unique
    private static final int INJECTION_DURATION_TICKS = 10 * 60 * 20;

    @Unique
    private static final VoxelShape VA_BOTTOM_NORTH = Stream.of(
        Block.box(0, 0, -1, 3, 13, 13),
        Block.box(13, 0, -1, 16, 13, 13),
        Block.box(3, 6, 1, 13, 8, 12),
        Block.box(3, 3, 0, 13, 6, 2),
        Block.box(3, 0, -1, 13, 3, 1),
        Block.box(3, 8, 11, 13, 12, 13),
        Block.box(3, 12, 12.33, 13, 17, 14.33)
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();
    @Unique
    private static final VoxelShape VA_BOTTOM_EAST = UtilLib.rotateShape(VA_BOTTOM_NORTH, UtilLib.RotationAmount.NINETY);
    @Unique
    private static final VoxelShape VA_BOTTOM_SOUTH = UtilLib.rotateShape(VA_BOTTOM_NORTH, UtilLib.RotationAmount.HUNDRED_EIGHTY);
    @Unique
    private static final VoxelShape VA_BOTTOM_WEST = UtilLib.rotateShape(VA_BOTTOM_NORTH, UtilLib.RotationAmount.TWO_HUNDRED_SEVENTY);

    @Unique
    private static final VoxelShape VA_TOP_NORTH = Block.box(3, 1, 13.66, 13, 6, 15.66);
    @Unique
    private static final VoxelShape VA_TOP_EAST = UtilLib.rotateShape(VA_TOP_NORTH, UtilLib.RotationAmount.NINETY);
    @Unique
    private static final VoxelShape VA_TOP_SOUTH = UtilLib.rotateShape(VA_TOP_NORTH, UtilLib.RotationAmount.HUNDRED_EIGHTY);
    @Unique
    private static final VoxelShape VA_TOP_WEST = UtilLib.rotateShape(VA_TOP_NORTH, UtilLib.RotationAmount.TWO_HUNDRED_SEVENTY);

    protected MedChairBlockMixin(Properties properties) {
        super(properties);
    }

    @Shadow
    private boolean handleInjections(Player player, Level world, ItemStack stack, BlockPos pos) {
        throw new AssertionError();
    }

    @Redirect(
        method = "handleSanguinareInjection",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/effects/SanguinareEffect;addRandom(Lnet/minecraft/world/entity/LivingEntity;ZZ)V"
        ),
        remap = false
    )
    private void vampirismAdditions$setInjectionSanguinareDuration(LivingEntity entity, boolean player, boolean force) {
        if (entity instanceof Player p) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.prepareForIndependentConversion(p);
        }
        de.teamlapen.vampirism.effects.SanguinareEffectInstance sang = new de.teamlapen.vampirism.effects.SanguinareEffectInstance(INJECTION_DURATION_TICKS);
        if (!de.teamlapen.vampirism.config.VampirismConfig.BALANCE.canCancelSanguinare.get()) {
            sang.setCurativeItems(new java.util.ArrayList<>());
        }
        entity.addEffect(sang);
    }

    @Inject(method = "getOtherBlockDirection", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$verticalOtherDirection(BlockState state, CallbackInfoReturnable<Direction> cir) {
        cir.setReturnValue(state.getValue(MedChairBlock.PART) == MedChairBlock.EnumPart.BOTTOM ? Direction.UP : Direction.DOWN);
    }

    @Inject(method = "getStateForPlacement", at = @At("HEAD"), cancellable = true, remap = true)
    private void vampirismAdditions$verticalPlacement(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        Level level = context.getLevel();
        BlockPos abovePos = context.getClickedPos().above();
        if (!level.getBlockState(abovePos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(abovePos)) {
            cir.setReturnValue(null);
            return;
        }
        cir.setReturnValue(this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()));
    }

    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true, remap = true)
    private void vampirismAdditions$hideTopRenderShape(BlockState state, CallbackInfoReturnable<RenderShape> cir) {
        cir.setReturnValue(state.getValue(MedChairBlock.PART) == MedChairBlock.EnumPart.BOTTOM ? RenderShape.MODEL : RenderShape.INVISIBLE);
    }

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true, remap = true)
    private void vampirismAdditions$newChairShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        boolean bottom = state.getValue(MedChairBlock.PART) == MedChairBlock.EnumPart.BOTTOM;
        VoxelShape shape = switch (state.getValue(FACING)) {
            case EAST -> bottom ? VA_BOTTOM_EAST : VA_TOP_EAST;
            case SOUTH -> bottom ? VA_BOTTOM_SOUTH : VA_TOP_SOUTH;
            case WEST -> bottom ? VA_BOTTOM_WEST : VA_TOP_WEST;
            default -> bottom ? VA_BOTTOM_NORTH : VA_TOP_NORTH;
        };
        cir.setReturnValue(shape);
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true, remap = true)
    private void vampirismAdditions$sitOnChairWhenEmpty(BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit,
                                                        CallbackInfoReturnable<InteractionResult> cir) {
        if (!player.isAlive()) return;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            MedChairBlock.EnumPart part = state.getValue(MedChairBlock.PART);
            Direction backDirection = state.getValue(FACING);
            Direction hitDirection = hit.getDirection();

            if (part == MedChairBlock.EnumPart.BOTTOM && (hitDirection == Direction.UP || hitDirection == backDirection)) {
                player.awardStat(ModStats.interact_with_injection_chair);
                SitUtil.startSitting(player, level, pos, 0.525D);
                cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
            if (part == MedChairBlock.EnumPart.TOP && hitDirection == backDirection && level.getBlockState(pos.below()).is(this)) {
                player.awardStat(ModStats.interact_with_injection_chair);
                SitUtil.startSitting(player, level, pos.below(), 0.525D);
                cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
                return;
            }
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }

        // If another player is sitting in this chair, inject them instead of the clicking player
        if (stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_GARLIC.get())
            || stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_SANGUINARE.get())) {
            BlockPos basePos = state.getValue(MedChairBlock.PART) == MedChairBlock.EnumPart.BOTTOM ? pos : pos.below();
            Player seated = vampirismAdditions$getSeatedPlayer(level, basePos);
            if (seated != null && seated != player && seated.isAlive()) {
                if (this.handleInjections(seated, level, stack, basePos)) {
                    player.awardStat(ModStats.interact_with_injection_chair);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        if (stack.isEmpty()) {
                            player.getInventory().removeItem(stack);
                        }
                    }
                }
                cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
            }
        }
    }

    @Unique
    private static Player vampirismAdditions$getSeatedPlayer(Level level, BlockPos basePos) {
        if (!level.isClientSide) {
            SitEntity sit = SitUtil.getSitEntity(level, basePos);
            if (sit != null && sit.getFirstPassenger() instanceof Player p) {
                return p;
            }
            return null;
        }
        var sits = level.getEntitiesOfClass(SitEntity.class, new net.minecraft.world.phys.AABB(basePos).inflate(0.5D));
        for (SitEntity sit : sits) {
            if (sit.getFirstPassenger() instanceof Player p) {
                return p;
            }
        }
        return null;
    }

    @Inject(method = "playerWillDestroy", at = @At("HEAD"), remap = true)
    private void vampirismAdditions$discardSitOnDestroy(Level level, BlockPos pos, BlockState state, Player player, CallbackInfo ci) {
        if (!level.isClientSide) {
            BlockPos basePos = state.getValue(MedChairBlock.PART) == MedChairBlock.EnumPart.BOTTOM ? pos : pos.below();
            SitEntity sit = SitUtil.getSitEntity(level, basePos);
            if (sit != null) {
                sit.discard();
            }
        }
    }

    @Override
    public boolean vampirismAdditions$tryUseInjection(Player target, Player actor, Level level, ItemStack stack, BlockPos pos, InteractionHand hand) {
        if (!target.isAlive()) return false;
        if (this.handleInjections(target, level, stack, pos)) {
            actor.awardStat(ModStats.interact_with_injection_chair);
            if (!actor.getAbilities().instabuild) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    actor.getInventory().removeItem(stack);
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public Vec3 getStandUpLocation(Level level, BlockPos pos, Entity entity, Direction facing) {
        Vec3 result = SitUtil.tryMultipleStandUpLocations(
            entity, level,
            pos.relative(facing),
            pos.above(),
            pos.relative(facing.getCounterClockWise()),
            pos.relative(facing.getClockWise())
        );
        return result != null ? result : Vec3.atBottomCenterOf(pos);
    }

    @Override
    public float getSitRotation(BlockState state, SitEntity sitEntity, Player player) {
        return state.getValue(FACING).toYRot();
    }
}
