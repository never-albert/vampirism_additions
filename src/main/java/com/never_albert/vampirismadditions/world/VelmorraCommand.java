package com.never_albert.vampirismadditions.world;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.DraculaEntity;
import com.never_albert.vampirismadditions.registry.ModEntities;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class VelmorraCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("velmorra")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter").executes(ctx -> {
                    try {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        if (VelmorraDimension.teleportToVelmorra(player)) {
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.velmorra.entered"), true);
                            return 1;
                        }
                        ctx.getSource().sendFailure(Component.literal("Velmorra dimension not found."));
                        return 0;
                    } catch (Throwable t) {
                        VampirismAdditions.LOGGER.error("Failed to execute /velmorra enter", t);
                        ctx.getSource().sendFailure(Component.literal("Error: " + t.getClass().getSimpleName() + ": " + t.getMessage()));
                        return 0;
                    }
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (VelmorraDimension.teleportToOverworld(player)) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.velmorra.left"), true);
                        return 1;
                    }
                    return 0;
                }))
                .then(Commands.literal("summon").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    if (level.dimension().equals(VelmorraDimension.VELMORRA_LEVEL)) {
                        VelmorraDimension.ensureArena(level);
                    }
                    DraculaEntity dracula = ModEntities.DRACULA.get().create(level);
                    if (dracula != null) {
                        var pos = ctx.getSource().getPosition();
                        dracula.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
                        level.addFreshEntity(dracula);
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.velmorra.summoned"), true);
                        return 1;
                    }
                    return 0;
                }))
                .then(Commands.literal("portal").executes(ctx -> {
                    try {
                        ServerLevel level = ctx.getSource().getLevel();
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        var tpl = level.getStructureManager().get(
                            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "velmorra_portal"));
                        if (tpl.isPresent()) {
                            var pos = player.blockPosition().offset(2, 0, 2);
                            var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                                .addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.STRUCTURE_BLOCK);
                            tpl.get().placeInWorld(level, pos, pos, settings, level.getRandom(), 2);
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.vampirism_additions.velmorra.portal_placed"), true);
                            return 1;
                        }
                        ctx.getSource().sendFailure(Component.literal("Structure template velmorra_portal not found."));
                        return 0;
                    } catch (Throwable t) {
                        VampirismAdditions.LOGGER.error("Failed to execute /velmorra portal", t);
                        ctx.getSource().sendFailure(Component.literal("Error: " + t.getClass().getSimpleName() + ": " + t.getMessage()));
                        return 0;
                    }
                }))
        );
    }
}
