package com.never_albert.vampirismadditions.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.never_albert.vampirismadditions.capability.KingData;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.command.LordCommand;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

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

    @Inject(method = "setLevel", at = @At("HEAD"), cancellable = true)
    private static void vampirismAdditions$allowKingLevel6(
        CommandContext<CommandSourceStack> context,
        int level,
        Collection<ServerPlayer> players,
        CallbackInfoReturnable<Integer> cir
    ) {
        if (level < 6) {
            for (ServerPlayer player : players) {
                KingData.leaveKing(player);
            }
            return;
        }

        boolean handledAny = false;
        for (ServerPlayer player : players) {
            FactionPlayerHandler handler = FactionPlayerHandler.get(player);
            IPlayableFaction<?> faction = handler.getCurrentFaction();
            if (faction == VReference.VAMPIRE_FACTION) {
                if (handler.getCurrentLevel() < 14) {
                    handler.setFactionLevel(VReference.VAMPIRE_FACTION, 14);
                }
                handler.setLordLevel(5);
                KingData.becomeKing(player);
                boolean female = handler.titleGender() == IPlayableFaction.TitleGender.FEMALE;
                String key = female ? "message.vampirism_additions.become_queen" : "message.vampirism_additions.become_king";
                player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                context.getSource().sendSuccess(() -> Component.translatable(
                    "command.vampirism.base.lord.successful",
                    player.getName(),
                    faction.getName(),
                    handler.getLordLevel()
                ), true);
                handledAny = true;
            } else if (faction == VReference.HUNTER_FACTION) {
                if (handler.getCurrentLevel() < 14) {
                    handler.setFactionLevel(VReference.HUNTER_FACTION, 14);
                }
                handler.setLordLevel(5);
                KingData.becomeMarshall(player);
                player.displayClientMessage(Component.translatable("message.vampirism_additions.become_marshall")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                context.getSource().sendSuccess(() -> Component.translatable(
                    "command.vampirism.base.lord.successful",
                    player.getName(),
                    faction.getName(),
                    handler.getLordLevel()
                ), true);
                handledAny = true;
            }
        }
        if (handledAny) {
            cir.setReturnValue(0);
        }
    }
}
