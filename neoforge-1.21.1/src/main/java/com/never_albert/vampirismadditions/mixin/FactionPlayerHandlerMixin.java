package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.KingData;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FactionPlayerHandler.class, remap = false)
public abstract class FactionPlayerHandlerMixin {
    @Shadow
    @Final
    private Player player;

    @Shadow
    private int currentLevel;

    @Shadow
    private IPlayableFaction.TitleGender titleGender;

    @Inject(method = "getLordLevel", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$kingLordLevel6(CallbackInfoReturnable<Integer> cir) {
        if (this.player != null) {
            var kd = ModAttachments.getKingData(this.player);
            if (kd.isKing() || kd.isMarshall()) {
                cir.setReturnValue(6);
            }
        }
    }

    @Inject(method = "getLordTitle", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$kingTitle(CallbackInfoReturnable<Component> cir) {
        if (this.player != null) {
            var kd = ModAttachments.getKingData(this.player);
            if (kd.isKing()) {
                boolean female = this.titleGender == IPlayableFaction.TitleGender.FEMALE;
                String key = female
                    ? "text.vampirism_additions.lord_title.vampire.female.king"
                    : "text.vampirism_additions.lord_title.vampire.male.king";
                cir.setReturnValue(Component.translatable(key));
            } else if (kd.isMarshall()) {
                cir.setReturnValue(Component.translatable("text.vampirism_additions.lord_title.hunter.marshall"));
            }
        }
    }

    @Inject(method = "leaveFaction", at = @At("RETURN"))
    private void vampirismAdditions$clearKingOnLeave(boolean die, CallbackInfo ci) {
        if (this.player != null) {
            KingData.leaveKing(this.player);
        }
    }

    @Redirect(
        method = "setLordLevel(IZ)Z",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/api/entity/factions/IPlayableFaction;getHighestReachableLevel()I"
        )
    )
    private int vampirismAdditions$allowLordAtLevel14InSetLordLevel(IPlayableFaction<?> faction) {
        if (faction == VReference.VAMPIRE_FACTION && this.currentLevel >= 14) {
            return this.currentLevel;
        }
        return faction.getHighestReachableLevel();
    }

    @Redirect(
        method = "setFactionAndLevel",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/api/entity/factions/IPlayableFaction;getHighestReachableLevel()I",
            ordinal = 1
        )
    )
    private int vampirismAdditions$keepLordAtLevel14InSetFactionAndLevel(IPlayableFaction<?> faction) {
        if (faction == VReference.VAMPIRE_FACTION && this.currentLevel >= 14) {
            return this.currentLevel;
        }
        return faction.getHighestReachableLevel();
    }
}
