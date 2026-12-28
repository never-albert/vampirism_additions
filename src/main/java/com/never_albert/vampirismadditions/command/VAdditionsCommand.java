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
        );
    }
}
