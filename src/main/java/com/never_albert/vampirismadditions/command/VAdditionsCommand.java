package com.never_albert.vampirismadditions.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.capability.WingStyle;
import com.never_albert.vampirismadditions.network.ModNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class VAdditionsCommand {
    private static final SuggestionProvider<CommandSourceStack> STYLE_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (WingStyle style : WingStyle.values()) {
            suggestions.add(String.valueOf(style.getId()));
            suggestions.add(style.getKey());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("vadditions")
                .then(Commands.literal("wings")
                    .executes(ctx -> {
                        StringBuilder sb = new StringBuilder("Wing styles (/vadditions wings <id|name>):");
                        for (WingStyle style : WingStyle.values()) {
                            sb.append("\n ").append(style.getId()).append(" (").append(style.getKey()).append(") - ").append(style.getDisplayName());
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    })
                    .then(Commands.argument("style", StringArgumentType.word())
                        .suggests(STYLE_SUGGESTIONS)
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String arg = StringArgumentType.getString(ctx, "style");
                            WingStyle style = WingStyle.parse(arg);
                            if (style == null) {
                                ctx.getSource().sendFailure(Component.literal("Unknown wing style '" + arg + "'. Use /vadditions wings to list all styles (1-12)."));
                                return 0;
                            }
                            BatWingsProvider.get(player).ifPresent(data -> {
                                data.setWingStyle(style);
                                if (data.canUseWings(player) && data.getWingsState() == BatWingsData.WingsState.CLOSED) {
                                    data.openWings(player);
                                }
                                ModNetwork.syncToTrackingAndSelf(player);
                            });
                            String controls = style.isWingsReborn()
                                ? " (',' toggle wings, Left Alt fly)"
                                : " (',' toggle wings, Space glide/flap)";
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("Wings set to " + style.getId() + " - " + style.getDisplayName() + controls),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(com.never_albert.vampirismadditions.bloodmoon.BloodMoonCommand.build())
                .then(Commands.literal("bloodrift")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.literal("spawn")
                        .executes(ctx -> {
                            net.minecraft.server.level.ServerLevel overworld = ctx.getSource().getServer().getLevel(net.minecraft.world.level.Level.OVERWORLD);
                            if (overworld == null) return 0;
                            net.minecraft.core.BlockPos pos = com.never_albert.vampirismadditions.rift.BloodRiftManager.spawnRiftNearRandomPlayer(overworld);
                            if (pos == null) {
                                ctx.getSource().sendFailure(Component.literal("No players in Overworld to spawn a Blood Rift near."));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Blood Rift spawned at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()), true);
                            return 1;
                        })
                    )
                    .then(Commands.literal("clear")
                        .executes(ctx -> {
                            net.minecraft.server.level.ServerLevel overworld = ctx.getSource().getServer().getLevel(net.minecraft.world.level.Level.OVERWORLD);
                            if (overworld == null) return 0;
                            int cleared = com.never_albert.vampirismadditions.rift.BloodRiftManager.clearAllRifts(overworld);
                            ctx.getSource().sendSuccess(() -> Component.literal("Cleared " + cleared + " active Blood Rift(s)."), true);
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("heritage")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            var data = com.never_albert.vampirismadditions.heritage.HeritageWorldData.getData(player.server);
                            var pending = com.never_albert.vampirismadditions.heritage.HeritageManager.getPendingMembership(player);
                            var stored = com.never_albert.vampirismadditions.heritage.HeritageManager.getMembership(player);
                            var history = data.getHeritagesForPlayer(player.getUUID());
                            if (pending.isEmpty() && stored.isEmpty() && history.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("No heritage conversion has been detected for you."));
                                return 0;
                            }
                            pending.ifPresent(m -> ctx.getSource().sendSuccess(() -> Component.literal(
                                "Pending heritage: origin=%s, id=%s, named_npc=%s".formatted(
                                    m.origin().name().toLowerCase(java.util.Locale.ROOT), m.heritageId(), m.namedNpc() == null ? "none" : m.namedNpc())), false));
                            stored.ifPresent(m -> ctx.getSource().sendSuccess(() -> Component.literal(
                                "Current heritage: origin=%s, id=%s, named_npc=%s, members=%d".formatted(
                                    m.origin().name().toLowerCase(java.util.Locale.ROOT), m.heritageId(), m.namedNpc() == null ? "none" : m.namedNpc(),
                                    data.getMembers(m.heritageId()).size())), false));
                            return 1;
                        })
                    )
                    .then(Commands.literal("run_away")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (com.never_albert.vampirismadditions.heritage.HeritageManager.getMembership(player).isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("No stored heritage exists for you."));
                                return 0;
                            }
                            com.never_albert.vampirismadditions.heritage.HeritageManager.runAwayFromHeritage(player);
                            ctx.getSource().sendSuccess(() -> Component.literal("You ran away from your heritage and received a new independent heritage."), false);
                            return 1;
                        })
                    )
                    .then(Commands.literal("research")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            net.minecraft.world.item.ItemStack held = player.getMainHandItem();
                            String target = com.never_albert.vampirismadditions.item.HeritageBookItem.getTargetName(held);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.translatable("message.vampirism_additions.heritage_book.needs_name"));
                                return 0;
                            }
                            com.never_albert.vampirismadditions.item.HeritageBookItem.setResearch(
                                held,
                                com.never_albert.vampirismadditions.heritage.HeritageLibrary.RESEARCH_DURATION,
                                java.util.Optional.of(player.getUUID())
                            );
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.heritage.researched", target), false);
                            return 1;
                        })
                    )
                )
        );
    }
}
