package com.never_albert.vampirismadditions;

import com.mojang.logging.LogUtils;
import com.never_albert.vampirismadditions.compat.JerCompat;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModActions;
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
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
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

    public VampirismAdditions(FMLJavaModLoadingContext context) {
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, com.never_albert.vampirismadditions.config.ModConfig.SPEC);
        IEventBus modEventBus = context.getModEventBus();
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
        com.never_albert.vampirismadditions.registry.ModEnchantments.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModRecipes.register(modEventBus);
        ModActions.register(modEventBus);
        ModSkills.register(modEventBus);
        ModKingContent.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModMapDecorations.register(modEventBus);
        com.never_albert.vampirismadditions.registry.ModMinionTasks.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onBuildCreativeTab);
        modEventBus.addListener(this::onLoadComplete);
        LOGGER.info("Initializing {}", MOD_ID);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            com.never_albert.vampirismadditions.registry.ModPotions.registerPotionMixes();
            com.never_albert.vampirismadditions.registry.ModMapDecorations.registerStatFormatters();
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(ModItems.SYRINGE_EMPTY.get(),
                com.never_albert.vampirismadditions.item.BloodSyringeItem.createDispenseBehavior());
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(ModItems.QUARREL_BLEEDING.get(),
                ModItems.QUARREL_BLEEDING.get().createDispenseBehavior());
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(ModItems.QUARREL_GARLIC.get(),
                ModItems.QUARREL_GARLIC.get().createDispenseBehavior());
        });
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        List<ItemStack> toRemove = new ArrayList<>();
        for (var entry : event.getEntries()) {
            ItemStack stack = entry.getKey();
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if ("vampirism".equals(id.getNamespace()) && REMOVED_VAMPIRISM_ITEMS.contains(id.getPath())) {
                toRemove.add(stack);
            }
        }
        for (ItemStack stack : toRemove) {
            event.getEntries().remove(stack);
        }
    }

    private void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(JerCompat::register);
    }
}
