package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1:1 backport of Vampirism 26.1.2 SundamageRegistry & VampirePlayer sun protection (NeoForge 1.21.1):
 * - Entities with ModEffects.AURA_OF_DARKNESS do not take sun damage.
 * - Players in ModActions.MIST form do not take sun damage.
 */
@Mixin(value = Helper.class, remap = false)
public abstract class HelperMixin {
    @Inject(
        method = "gettingSundamge(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/util/profiling/ProfilerFiller;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void vampirismAdditions$protectFromSun(LivingEntity entity, LevelAccessor iWorld, ProfilerFiller profiler, CallbackInfoReturnable<Boolean> cir) {
        if (entity.hasEffect(ModEffects.AURA_OF_DARKNESS)) {
            cir.setReturnValue(false);
            return;
        }
        if (entity instanceof Player player) {
            boolean mist = VampirePlayer.getOpt(player)
                .map(vp -> ModActions.MIST.get() instanceof de.teamlapen.vampirism.api.entity.player.actions.ILastingAction<de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer> lasting
                    && vp.getActionHandler().isActionActive(lasting))
                .orElse(false);
            if (mist) {
                cir.setReturnValue(false);
            }
        }
    }
}
