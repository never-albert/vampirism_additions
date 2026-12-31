package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.api.entity.IBiteableEntity;
import de.teamlapen.vampirism.api.entity.IExtendedCreatureVampirism;
import de.teamlapen.vampirism.api.entity.hunter.IHunterMob;
import de.teamlapen.vampirism.core.ModSounds;
import de.teamlapen.vampirism.entity.ExtendedCreature;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 1:1 backport of Vampirism 26.1.2 SyringeItem (Forge 1.20.1).
 */
public class BloodSyringeItem extends Item {
    public static final int USE_DURATION = 40;
    public static final int LEVELS_PER_FILL = 1;
    private static final double MAX_FACING_ANGLE = 30.0D;
    private static final double TARGET_SLOWDOWN = -0.75D;
    private static final UUID SLOWDOWN_UUID = UUID.fromString("4b7a3f10-21c5-4b11-8e23-90a1b2c3d4e5");

    private static final WeakHashMap<Player, LivingEntity> TARGET_MAP = new WeakHashMap<>();

    public BloodSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        if (!isPlayerFacingEntity(player, target)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.CONSUME;
        }
        Optional<? extends IBiteableEntity> biteableOpt = getBiteable(target);
        if (biteableOpt.isEmpty() || !canDrainEntity(target, biteableOpt.get())) {
            return InteractionResult.PASS;
        }

        TARGET_MAP.put(player, target);
        applySlowdown(target);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack stack, int remainingUseDuration) {
        if (!(livingEntity instanceof Player player) || level.isClientSide()) return;
        LivingEntity target = TARGET_MAP.get(player);
        if (target == null || !target.isAlive() || !isPlayerFacingEntity(player, target) || target.distanceToSqr(player) > 36.0D) {
            player.stopUsingItem();
        }
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity livingEntity) {
        if (!(livingEntity instanceof Player player) || level.isClientSide()) return stack;
        LivingEntity target = TARGET_MAP.remove(player);
        if (target == null) return stack;
        removeSlowdown(target);
        if (!target.isAlive()) return stack;

        Optional<? extends IBiteableEntity> biteableOpt = getBiteable(target);
        if (biteableOpt.isPresent() && canDrainEntity(target, biteableOpt.get())) {
            int drained = drainBlood(target, biteableOpt.get());
            if (drained > 0) {
                ItemStack filledStack = new ItemStack(ModItems.SYRINGE_BLOOD.get());
                level.playSound(null, player.blockPosition(), ModSounds.VAMPIRE_BITE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                if (!player.getAbilities().instabuild) {
                    if (stack.getCount() == 1) {
                        return filledStack;
                    }
                    stack.shrink(1);
                    if (!player.getInventory().add(filledStack)) {
                        player.drop(filledStack, false);
                    }
                } else {
                    player.getInventory().add(filledStack);
                }
            }
        }
        return stack;
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            LivingEntity target = TARGET_MAP.remove(player);
            if (target != null) {
                removeSlowdown(target);
            }
        }
    }

    public static boolean canDrainEntity(LivingEntity target, IBiteableEntity biteable) {
        if (isPoisonous(target)) return false;
        if (target instanceof PathfinderMob mob) {
            return ExtendedCreature.getSafe(mob)
                .map(c -> c.canBeBitten(null) && c.getBlood() > LEVELS_PER_FILL && c.getBloodLevelRelative() > 0.25F)
                .orElse(false);
        }
        if (target instanceof Player tp) {
            return VampirePlayer.getOpt(tp)
                .map(vp -> vp.getLevel() == 0 && vp.canBeBitten(null))
                .orElse(false);
        }
        return biteable.canBeBitten(null);
    }

    public static int drainBlood(LivingEntity target, IBiteableEntity biteable) {
        if (target instanceof PathfinderMob mob) {
            return ExtendedCreature.getSafe(mob).map(c -> {
                if (c.getBlood() > LEVELS_PER_FILL) {
                    c.setBlood(c.getBlood() - LEVELS_PER_FILL);
                    return LEVELS_PER_FILL;
                }
                return 0;
            }).orElse(0);
        }
        return biteable.onBite(null);
    }

    public static boolean isPlayerFacingEntity(Player player, Entity target) {
        Vec3 lookVec = player.getLookAngle();
        Vec3 toTarget = target.position().add(0.0D, target.getBbHeight() / 2.0D, 0.0D)
            .subtract(player.getEyePosition()).normalize();
        double dot = Mth.clamp(lookVec.dot(toTarget), -1.0D, 1.0D);
        return Math.toDegrees(Math.acos(dot)) <= MAX_FACING_ANGLE;
    }

    private static void applySlowdown(LivingEntity target) {
        var attribute = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null || attribute.getModifier(SLOWDOWN_UUID) != null) return;
        attribute.addTransientModifier(new AttributeModifier(SLOWDOWN_UUID, "Syringe Drain Slowdown", TARGET_SLOWDOWN, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void removeSlowdown(LivingEntity target) {
        var attribute = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null) return;
        attribute.removeModifier(SLOWDOWN_UUID);
    }

    public static Optional<? extends IBiteableEntity> getBiteable(Entity target) {
        if (target instanceof PathfinderMob mob && mob.isAlive()) {
            return ExtendedCreature.getSafe(mob).resolve();
        }
        if (target instanceof Player targetPlayer) {
            return VampirePlayer.getOpt(targetPlayer).resolve();
        }
        if (target instanceof IBiteableEntity biteableEntity) {
            return Optional.of(biteableEntity);
        }
        return Optional.empty();
    }

    public static boolean isPoisonous(Entity entity) {
        return entity instanceof IHunterMob
            || (entity instanceof PathfinderMob mob && ExtendedCreature.getSafe(mob).map(IExtendedCreatureVampirism::hasPoisonousBlood).orElse(false));
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return USE_DURATION;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.syringe_empty").withStyle(ChatFormatting.GRAY));
    }

    public static OptionalDispenseItemBehavior createDispenseBehavior() {
        return new OptionalDispenseItemBehavior() {
            @Override
            protected @NotNull ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
                ServerLevel level = source.getLevel();
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, new AABB(targetPos), LivingEntity::isAlive);
                for (LivingEntity entity : entities) {
                    Optional<? extends IBiteableEntity> opt = getBiteable(entity);
                    if (opt.isPresent() && canDrainEntity(entity, opt.get()) && drainBlood(entity, opt.get()) > 0) {
                        level.playSound(null, targetPos, ModSounds.VAMPIRE_BITE.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
                        this.setSuccess(true);
                        ItemStack filled = new ItemStack(ModItems.SYRINGE_BLOOD.get());
                        stack.shrink(1);
                        if (stack.isEmpty()) return filled;
                        if (source.<DispenserBlockEntity>getEntity().addItem(filled) < 0) {
                            net.minecraft.world.Containers.dropItemStack(level, targetPos.getX() + 0.5D, targetPos.getY() + 0.5D, targetPos.getZ() + 0.5D, filled);
                        }
                        return stack;
                    }
                }
                this.setSuccess(false);
                return stack;
            }
        };
    }
}
