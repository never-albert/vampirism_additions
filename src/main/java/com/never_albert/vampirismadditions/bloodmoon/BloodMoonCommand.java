package com.never_albert.vampirismadditions.bloodmoon;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class BloodMoonCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("bloodmoon")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("start").executes(ctx -> {
                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                    if (overworld == null) return 0;
                    if (!BloodMoonManager.isNight(overworld)) {
                        overworld.setDayTime(Math.floorDiv(overworld.getDayTime(), 24000L) * 24000L + 13000L);
                    }
                    BloodMoonManager.start(overworld);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.bloodmoon.started"), true);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                    if (overworld == null) return 0;
                    BloodMoonManager.stop(overworld);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.bloodmoon.stopped"), true);
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                    if (overworld == null) return 0;
                    BloodMoonData data = BloodMoonData.get(overworld);
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                        "command.vampirism_additions.bloodmoon.status",
                        data.isActive() ? "ON" : "OFF",
                        String.format("%.1f", data.getChance()),
                        String.format("%.1f", data.getEffectsRatio())
                    ), false);
                    return 1;
                }))
                .then(Commands.literal("chance")
                    .then(Commands.argument("percent", DoubleArgumentType.doubleArg(0.0D, 100.0D))
                        .executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                            if (overworld == null) return 0;
                            double value = DoubleArgumentType.getDouble(ctx, "percent");
                            BloodMoonData.get(overworld).setChance(value);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                "command.vampirism_additions.bloodmoon.chance",
                                String.format("%.1f", value)
                            ), true);
                            return 1;
                        })))
                .then(Commands.literal("ratio")
                    .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.1D, 5.0D))
                        .executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                            if (overworld == null) return 0;
                            double value = DoubleArgumentType.getDouble(ctx, "value");
                            BloodMoonData.get(overworld).setEffectsRatio(value);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                "command.vampirism_additions.bloodmoon.ratio",
                                String.format("%.1f", value)
                            ), true);
                            return 1;
                        })))
        );
    }
}
