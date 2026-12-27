package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = FactionPlayerHandler.class, remap = false)
public abstract class FactionPlayerHandlerMixin {
    @Shadow
    private int currentLevel;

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
