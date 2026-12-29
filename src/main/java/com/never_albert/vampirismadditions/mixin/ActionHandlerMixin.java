package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.entity.player.actions.ActionHandler;
import de.teamlapen.vampirism.entity.player.vampire.actions.VampireActions;
import de.teamlapen.vampirism.util.RegUtil;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks Mist and Freeze activation while a vampire is marked by Inquisitor (Forge 1.20.1).
 */
@Mixin(value = ActionHandler.class, remap = false)
public abstract class ActionHandlerMixin<T extends IFactionPlayer<T>> {

    @Shadow
    @Final
    private T player;

    @Shadow
    @Final
    private Object2IntMap<ResourceLocation> activeTimers;

    @Inject(method = "toggleAction", at = @At("HEAD"), cancellable = true, remap = false)
    private void va$blockSealedVampireActions(IAction<T> action, IAction.ActivationContext context, CallbackInfoReturnable<IAction.PERM> cir) {
        if (action == null) return;
        ResourceLocation id = RegUtil.id(action);
        if (this.activeTimers.containsKey(id)) {
            return;
        }
        if (action == ModActions.MIST.get() || action == VampireActions.FREEZE.get()) {
            Player p = this.player.getRepresentingPlayer();
            if (p != null && p.hasEffect(ModEffects.INQUISITOR_MARK.get())) {
                if (!p.level().isClientSide) {
                    p.displayClientMessage(
                        Component.translatable("message.vampirism_additions.inquisitor.blocked")
                            .withStyle(ChatFormatting.RED), true);
                }
                cir.setReturnValue(IAction.PERM.DISALLOWED);
            }
        }
    }
}
