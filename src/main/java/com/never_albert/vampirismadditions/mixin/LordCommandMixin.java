package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.command.LordCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LordCommand.class, remap = false)
public abstract class LordCommandMixin {
    @Redirect(
        method = "setLevel",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/api/entity/factions/IPlayableFaction;getHighestReachableLevel()I"
        )
    )
    private static int vampirismAdditions$lordCommandLevel14(IPlayableFaction<?> faction) {
        if (faction == VReference.VAMPIRE_FACTION) {
            return 14;
        }
        return faction.getHighestReachableLevel();
    }
}
