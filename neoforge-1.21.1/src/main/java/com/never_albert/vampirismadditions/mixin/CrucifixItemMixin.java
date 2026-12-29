package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.items.CrucifixItem;
import de.teamlapen.vampirism.mixin.accessor.EntityAccessor;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 CrucifixItem Crucifix Repelling skill (NeoForge 1.21.1):
 * - Regular RMB (when CRUCIFIX_REPELLING is enabled) triggers activePush scaled by determineSlowdown * 3
 *   and applies 10x base cooldown (70s / 50s / 30s = 1400 / 1000 / 600 ticks).
 * - Holding in hand while not on cooldown passively slows approaching vampires/undead at 25% strength.
 */
@Mixin(value = CrucifixItem.class, remap = false)
public abstract class CrucifixItemMixin {
    @Unique
    private static final int ACTIVE_PUSH_COOLDOWN_MULTIPLIER = 10;

    @Shadow
    @Final
    private static Set<CrucifixItem> all_crucifix;

    @Shadow
    protected abstract boolean affectsEntity(LivingEntity entity);

    @Shadow
    protected static int determineEntityTier(LivingEntity entity) {
        throw new AssertionError();
    }

    @Shadow
    protected abstract double determineSlowdown(int entityTier);

    @Shadow
    protected abstract int getRange(ItemStack stack);

    @Shadow
    protected abstract int getCooldown(ItemStack stack);

    @Unique
    private static boolean hasRepellingSkill(Player player) {
        return Helper.isHunter(player) && HunterPlayer.getOpt(player)
            .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.CRUCIFIX_REPELLING.get()))
            .orElse(false);
    }

    @Inject(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$activePushOnUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!hasRepellingSkill(player)) return;
        ItemStack stack = player.getItemInHand(hand);
        CrucifixItem self = (CrucifixItem) (Object) this;
        if (player.getCooldowns().isOnCooldown(self)) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            vampirismAdditions$activePush(serverLevel, player, stack);
        }
        int cd = this.getCooldown(stack) * ACTIVE_PUSH_COOLDOWN_MULTIPLIER;
        for (CrucifixItem c : all_crucifix) {
            player.getCooldowns().addCooldown(c, cd);
        }
        cir.setReturnValue(InteractionResultHolder.consume(stack));
    }

    @Inject(method = "inventoryTick(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V", at = @At("TAIL"))
    private void vampirismAdditions$passivePushWhenHeld(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held) return;
        CrucifixItem self = (CrucifixItem) (Object) this;
        if (player.getCooldowns().isOnCooldown(self)) return;
        if (!hasRepellingSkill(player)) return;
        vampirismAdditions$passivePushReduced(serverLevel, player, stack);
    }

    @Unique
    private void vampirismAdditions$activePush(ServerLevel level, LivingEntity entity, ItemStack stack) {
        for (LivingEntity nearbyEntity : level.getNearbyEntities(
            LivingEntity.class,
            TargetingConditions.forCombat().selector(this::affectsEntity),
            entity,
            entity.getBoundingBox().inflate(this.getRange(stack))
        )) {
            Vec3 diff = entity.position().subtract(nearbyEntity.position()).multiply(1, 0, 1);
            if (diff.lengthSqr() < 1.0E-7) continue;
            Vec3 baseVector = diff.normalize();
            Vec3 oldDelta = nearbyEntity.getDeltaMovement();
            double scale = this.determineSlowdown(determineEntityTier(nearbyEntity));
            Vec3 newDelta = oldDelta.subtract(baseVector.scale(scale * 3.0D));
            Vec3 collisionDelta = ((EntityAccessor) nearbyEntity).invoke_collide(newDelta);
            if (collisionDelta.y != newDelta.y && newDelta.y < 0) {
                newDelta = newDelta.multiply(1, 0, 1);
            }
            nearbyEntity.setDeltaMovement(newDelta);
            nearbyEntity.hurtMarked = true;
        }
    }

    @Unique
    private void vampirismAdditions$passivePushReduced(ServerLevel level, LivingEntity entity, ItemStack stack) {
        for (LivingEntity nearbyEntity : level.getNearbyEntities(
            LivingEntity.class,
            TargetingConditions.forCombat().selector(this::affectsEntity),
            entity,
            entity.getBoundingBox().inflate(this.getRange(stack))
        )) {
            Vec3 diff = entity.position().subtract(nearbyEntity.position()).multiply(1, 0, 1);
            if (diff.lengthSqr() < 1.0E-7) continue;
            Vec3 baseVector = diff.normalize();
            Vec3 oldDelta = nearbyEntity.getDeltaMovement();
            Vec3 horizontalDelta = oldDelta.multiply(1, 0, 1);
            double parallelScale = baseVector.dot(horizontalDelta);
            if (parallelScale > 0) {
                Vec3 parallelPart = baseVector.scale(parallelScale);
                double scale = this.determineSlowdown(determineEntityTier(nearbyEntity)) * 0.25D;
                Vec3 newDelta = oldDelta.subtract(parallelPart.scale(scale));
                if (newDelta.lengthSqr() > oldDelta.lengthSqr()) {
                    newDelta = Vec3.ZERO;
                }
                Vec3 collisionDelta = ((EntityAccessor) nearbyEntity).invoke_collide(newDelta);
                if (collisionDelta.y != newDelta.y && newDelta.y < 0) {
                    newDelta = newDelta.multiply(1, 0, 1);
                }
                nearbyEntity.setDeltaMovement(newDelta);
            }
        }
    }
}
