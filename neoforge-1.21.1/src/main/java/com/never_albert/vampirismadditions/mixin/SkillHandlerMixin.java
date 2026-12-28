package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.KingData;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.skill.IKingSkill;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.vampirism.entity.player.skills.SkillHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;

@Mixin(value = SkillHandler.class, remap = false)
public abstract class SkillHandlerMixin<T extends IFactionPlayer<T>> {
    @Shadow
    @Final
    private T player;

    @Shadow
    @Final
    private de.teamlapen.vampirism.api.entity.player.skills.ISkillPointProvider skillPoints;

    @Shadow
    @Final
    private ArrayList<ISkill<T>> enabledSkills;

    @Shadow
    public abstract boolean isSkillEnabled(ISkill<?> skill);

    @Inject(method = "getLeftSkillPoints", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$adjustLeftSkillPoints(CallbackInfoReturnable<Integer> cir) {
        if (this.skillPoints == null || this.skillPoints.ignoreSkillPointLimit(this.player)) return;
        Player p = this.player.getRepresentingPlayer();
        if (p == null) return;
        KingData data = ModAttachments.getKingData(p);
        int bonus = data.getExtraRegularSkillPoints();
        int regularSpent = 0;
        boolean hasRoyalSkill = false;
        for (ISkill<T> s : this.enabledSkills) {
            if (s instanceof IKingSkill kingSkill && kingSkill.requiresRoyalPoint()) {
                hasRoyalSkill = true;
            } else {
                regularSpent += s.getSkillPointCost();
            }
        }
        if (bonus != 0 || hasRoyalSkill) {
            int base = this.skillPoints.getSkillPoints(this.player);
            cir.setReturnValue(Math.max(0, base + bonus - regularSpent));
        }
    }

    @Inject(method = "canSkillBeEnabled(Lde/teamlapen/vampirism/api/entity/player/skills/ISkill;)Lde/teamlapen/vampirism/api/entity/player/skills/ISkillHandler$Result;", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$checkRoyalSkillPoints(ISkill<T> skill, CallbackInfoReturnable<ISkillHandler.Result> cir) {
        if (!(skill instanceof IKingSkill kingSkill)) return;
        Player p = this.player.getRepresentingPlayer();
        KingData data = ModAttachments.getKingData(p);
        if (!data.isKing() && !data.isMarshall()) {
            cir.setReturnValue(ISkillHandler.Result.LOCKED_BY_PLAYER_STATE);
            return;
        }
        if (kingSkill.requiresRoyalPoint() && data.getRoyalSkillPoints() <= 0) {
            cir.setReturnValue(ISkillHandler.Result.NO_POINTS);
        }
    }

    @Inject(method = "enableSkill(Lde/teamlapen/vampirism/api/entity/player/skills/ISkill;Z)V", at = @At("HEAD"))
    private void vampirismAdditions$trackRoyalEnable(ISkill<T> skill, boolean fromLoading, CallbackInfo ci) {
        if (fromLoading || !(skill instanceof IKingSkill kingSkill) || !kingSkill.requiresRoyalPoint()) return;
        if (this.isSkillEnabled(skill)) return;
        Player p = this.player.getRepresentingPlayer();
        KingData data = ModAttachments.getKingData(p);
        if (data.getRoyalSkillPoints() > 0) {
            data.spendRoyalSkillPoint();
            if (p instanceof ServerPlayer sp) {
                ModNetwork.syncKingToTrackingAndSelf(sp);
            }
        }
    }

    @Inject(method = "disableSkill(Lde/teamlapen/vampirism/api/entity/player/skills/ISkill;)V", at = @At("HEAD"))
    private void vampirismAdditions$trackRoyalDisable(ISkill<T> skill, CallbackInfo ci) {
        if (!(skill instanceof IKingSkill kingSkill) || !kingSkill.requiresRoyalPoint()) return;
        if (!this.isSkillEnabled(skill)) return;
        Player p = this.player.getRepresentingPlayer();
        KingData data = ModAttachments.getKingData(p);
        data.addRoyalSkillPoints(1);
        if (p instanceof ServerPlayer sp) {
            ModNetwork.syncKingToTrackingAndSelf(sp);
        }
    }
}
