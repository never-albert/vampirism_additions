package com.never_albert.vampirismadditions.capability;

import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * Stores Vampire King / Queen rank status and royal skill points for the King skill tree.
 */
public class KingData implements INBTSerializable<CompoundTag> {
    private boolean isKing = false;
    private boolean isMarshall = false;
    private int royalSkillPoints = 0;
    private int extraRegularSkillPoints = 0;

    public boolean isKing() {
        return isKing;
    }

    public void setKing(boolean king) {
        this.isKing = king;
    }

    public boolean isMarshall() {
        return isMarshall;
    }

    public void setMarshall(boolean marshall) {
        this.isMarshall = marshall;
    }

    public int getRoyalSkillPoints() {
        return royalSkillPoints;
    }

    public void setRoyalSkillPoints(int points) {
        this.royalSkillPoints = Math.max(0, Math.min(2, points));
    }

    public void addRoyalSkillPoints(int amount) {
        setRoyalSkillPoints(this.royalSkillPoints + amount);
    }

    public void spendRoyalSkillPoint() {
        if (this.royalSkillPoints > 0) {
            this.royalSkillPoints--;
        }
    }

    public int getExtraRegularSkillPoints() {
        return extraRegularSkillPoints;
    }

    public void setExtraRegularSkillPoints(int points) {
        this.extraRegularSkillPoints = Math.max(0, points);
    }

    public static void becomeKing(ServerPlayer player) {
        KingData data = ModAttachments.getKingData(player);
        boolean wasKing = data.isKing();
        data.setKing(true);
        if (!wasKing) {
            data.addRoyalSkillPoints(1);
            data.setExtraRegularSkillPoints(data.getExtraRegularSkillPoints() + 1);
            de.teamlapen.vampirism.entity.factions.FactionPlayerHandler.getOpt(player)
                .ifPresent(de.teamlapen.vampirism.entity.factions.FactionPlayerHandler::checkSkillTreeLocks);
            VampirePlayer.getOpt(player).ifPresent(vp -> {
                ISkillHandler<IVampirePlayer> handler = vp.getSkillHandler();
                if (!handler.isSkillEnabled(ModSkills.KING_ROOT.get())) {
                    handler.enableSkill(ModSkills.KING_ROOT.get(), true);
                }
            });
        }
        ModNetwork.syncKingToTrackingAndSelf(player);
    }

    public static void becomeMarshall(ServerPlayer player) {
        KingData data = ModAttachments.getKingData(player);
        boolean wasMarshall = data.isMarshall();
        data.setKing(false);
        data.setMarshall(true);
        if (!wasMarshall) {
            data.addRoyalSkillPoints(1);
            data.setExtraRegularSkillPoints(data.getExtraRegularSkillPoints() + 1);
            de.teamlapen.vampirism.entity.factions.FactionPlayerHandler.getOpt(player)
                .ifPresent(de.teamlapen.vampirism.entity.factions.FactionPlayerHandler::checkSkillTreeLocks);
            de.teamlapen.vampirism.entity.player.hunter.HunterPlayer.getOpt(player).ifPresent(hp -> {
                var handler = hp.getSkillHandler();
                if (!handler.isSkillEnabled(ModSkills.MARSHALL_ROOT.get())) {
                    handler.enableSkill(ModSkills.MARSHALL_ROOT.get(), true);
                }
            });
        }
        ModNetwork.syncKingToTrackingAndSelf(player);
    }

    public static void leaveKing(Player player) {
        KingData data = ModAttachments.getKingData(player);
        if (data.isKing() || data.isMarshall() || data.getRoyalSkillPoints() > 0 || data.getExtraRegularSkillPoints() > 0) {
            data.setKing(false);
            data.setMarshall(false);
            data.setRoyalSkillPoints(0);
            data.setExtraRegularSkillPoints(0);
            if (player instanceof ServerPlayer sp) {
                ModNetwork.syncKingToTrackingAndSelf(sp);
            }
        }
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("IsKing", this.isKing);
        tag.putBoolean("IsMarshall", this.isMarshall);
        tag.putInt("RoyalSkillPoints", this.royalSkillPoints);
        tag.putInt("ExtraRegularSkillPoints", this.extraRegularSkillPoints);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.isKing = tag.getBoolean("IsKing");
        this.isMarshall = tag.getBoolean("IsMarshall");
        this.royalSkillPoints = Math.max(0, Math.min(2, tag.getInt("RoyalSkillPoints")));
        this.extraRegularSkillPoints = Math.max(0, tag.getInt("ExtraRegularSkillPoints"));
    }
}
