package com.never_albert.vampirismadditions;

import com.mojang.logging.LogUtils;
import com.never_albert.vampirismadditions.compat.JerCompat;
import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModEntities;
import com.never_albert.vampirismadditions.registry.ModFluids;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModKingContent;
import com.never_albert.vampirismadditions.registry.ModSkills;
import com.never_albert.vampirismadditions.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Mod(VampirismAdditions.MOD_ID)
public class VampirismAdditions {
    public static final String MOD_ID = "vampirism_additions";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final Set<String> REMOVED_VAMPIRISM_ITEMS = Set.of(
        "vampire_cloak_black_blue",
        "vampire_cloak_black_red",
        "vampire_cloak_black_white",
        "vampire_cloak_red_black",
        "vampire_cloak_white_black",
        "heart_seeker_normal",
        "heart_seeker_enhanced",
        "heart_seeker_ultimate",
        "heart_striker_normal",
        "heart_striker_enhanced",
        "heart_striker_ultimate"
    );

    public VampirismAdditions(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, com.never_albert.vampirismadditions.config.ModConfig.SPEC);
        com.never_albert.vampirismadditions.registry.ModDataComponents.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModSounds.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModParticles.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModEffects.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModPotions.register(modEventBus);
        ModEntities.register(modEventBus);
        ModFluids.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModMenus.register(modEventBus);
        ModItems.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModRecipes.register(modEventBus);
        ModActions.register(modEventBus);
        ModSkills.register(modEventBus);
        ModKingContent.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModMapDecorations.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModMinionTasks.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onRegisterCapabilities);
        modEventBus.addListener(this::onBuildCreativeTab);
        modEventBus.addListener(this::onLoadComplete);
        LOGGER.info("Initializing {} (NeoForge 1.21.1)", MOD_ID);
    }

    private void commonSetup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.never_albert.vampirismadditions.registry.ModPotions.registerPotionMixes();
            com.never_albert.vampirismadditions.registry.ModMapDecorations.registerStatFormatters();
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(ModItems.SYRINGE_EMPTY.get(),
                com.never_albert.vampirismadditions.item.BloodSyringeItem.createDispenseBehavior());
            net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(ModItems.QUARREL_BLEEDING.get());
            net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(ModItems.QUARREL_GARLIC.get());
        });
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        List<ItemStack> toRemove = new ArrayList<>();
        for (var entry : event.getParentEntries()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(entry.getItem());
            if ("vampirism".equals(id.getNamespace()) && REMOVED_VAMPIRISM_ITEMS.contains(id.getPath())) {
                toRemove.add(entry);
            }
        }
        for (ItemStack stack : toRemove) {
            event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    private void onRegisterCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
            ModBlockEntities.BLOOD_SIEVE.get(),
            (be, side) -> be.getFluidHandler(side)
        );
    }

    private void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(JerCompat::register);
    }
}
