package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.BloodBurgerItem;
import com.never_albert.vampirismadditions.item.BloodMoonSealItem;
import com.never_albert.vampirismadditions.item.ColoredVampireCloakItem;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.item.PowerInjectionItem;
import com.never_albert.vampirismadditions.item.PureBlood6Item;
import com.never_albert.vampirismadditions.item.WeakVampireFangItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(VampirismAdditions.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, VampirismAdditions.MOD_ID);

    public static final DeferredItem<Item> LEECH_SWORD = ITEMS.register("leech_sword",
        () -> new LeechSwordItem(new Item.Properties()));

    public static final DeferredItem<Item> WEAK_VAMPIRE_FANG = ITEMS.register("weak_vampire_fang",
        () -> new WeakVampireFangItem(new Item.Properties()));

    public static final DeferredItem<Item> PURE_BLOOD_5 = ITEMS.register("pure_blood_5",
        () -> new PureBlood6Item(new Item.Properties()));

    public static final DeferredItem<Item> SOVEREIGN_BLOOD = ITEMS.register("sovereign_blood",
        () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> CRIMSON_SHARD = ITEMS.register("crimson_shard",
        () -> new com.never_albert.vampirismadditions.item.CrimsonShardItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_BURGER = ITEMS.register("blood_burger",
        () -> new BloodBurgerItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_BOTTLE_BUNDLE = ITEMS.register("blood_bottle_bundle",
        () -> new com.never_albert.vampirismadditions.item.BloodBottleBundleItem(new Item.Properties()));

    public static final DeferredItem<Item> MOON_PEARL = ITEMS.register("moon_pearl",
        () -> new com.never_albert.vampirismadditions.item.MoonPearlItem(new Item.Properties()));

    public static final DeferredItem<Item> GOLDEN_HEART = ITEMS.register("golden_heart",
        () -> new com.never_albert.vampirismadditions.item.GoldenHeartItem(new Item.Properties(), false));

    public static final DeferredItem<Item> ENCHANTED_GOLDEN_HEART = ITEMS.register("enchanted_golden_heart",
        () -> new com.never_albert.vampirismadditions.item.GoldenHeartItem(new Item.Properties().rarity(Rarity.RARE), true));

    public static final DeferredItem<Item> SERUM_INJECTION = ITEMS.register("serum_injection",
        () -> new com.never_albert.vampirismadditions.item.SerumInjectionItem(new Item.Properties()));

    public static final DeferredItem<Item> QUARREL_POUCH = ITEMS.register("quarrel_pouch",
        () -> new com.never_albert.vampirismadditions.item.QuarrelPouchItem(new Item.Properties()));

    public static final DeferredItem<Item> SHATTERED_ARMOR = ITEMS.register("shattered_armor",
        () -> new com.never_albert.vampirismadditions.item.ShatteredArmorItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_RAW_IRON = ITEMS.register("blood_infused_raw_iron",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_RAW_GOLD = ITEMS.register("blood_infused_raw_gold",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_IRON_INGOT = ITEMS.register("blood_infused_iron_ingot",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_GOLD_INGOT = ITEMS.register("blood_infused_gold_ingot",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_DIAMOND = ITEMS.register("blood_infused_diamond",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_INFUSED_NETHERITE_INGOT = ITEMS.register("blood_infused_netherite_ingot",
        () -> new com.never_albert.vampirismadditions.item.PureLevelItem(new Item.Properties().fireResistant()));

    public static final DeferredItem<Item> QUARREL_CLIP = ITEMS.register("quarrel_clip",
        () -> new com.never_albert.vampirismadditions.item.QuarrelClipItem(new Item.Properties(), false));

    public static final DeferredItem<Item> HEAVY_QUARREL_CLIP = ITEMS.register("heavy_quarrel_clip",
        () -> new com.never_albert.vampirismadditions.item.QuarrelClipItem(new Item.Properties().rarity(Rarity.UNCOMMON), true));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.CustomQuarrelItem> QUARREL_BLEEDING = ITEMS.register("quarrel_bleeding",
        () -> new com.never_albert.vampirismadditions.item.CustomQuarrelItem(com.never_albert.vampirismadditions.item.CustomQuarrelItem.QuarrelType.BLEEDING, new Item.Properties()));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.CustomQuarrelItem> QUARREL_GARLIC = ITEMS.register("quarrel_garlic",
        () -> new com.never_albert.vampirismadditions.item.CustomQuarrelItem(com.never_albert.vampirismadditions.item.CustomQuarrelItem.QuarrelType.GARLIC, new Item.Properties()));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.BloodSyringeItem> SYRINGE_EMPTY = ITEMS.register("syringe_empty",
        () -> new com.never_albert.vampirismadditions.item.BloodSyringeItem(new Item.Properties()));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.FilledBloodSyringeItem> SYRINGE_BLOOD = ITEMS.register("syringe_blood",
        () -> new com.never_albert.vampirismadditions.item.FilledBloodSyringeItem(new Item.Properties()));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.FabricFilterItem> FABRIC_FILTER = ITEMS.register("fabric_filter",
        () -> new com.never_albert.vampirismadditions.item.FabricFilterItem(new Item.Properties()));

    public static final DeferredItem<Item> HERITAGE_BOOK = ITEMS.register("heritage_book",
        () -> new com.never_albert.vampirismadditions.item.HeritageBookItem(new Item.Properties()));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> IRON_HEART_SEEKER = ITEMS.register("iron_heart_seeker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.SEEKER_IRON, false, false));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> DIAMOND_HEART_SEEKER = ITEMS.register("diamond_heart_seeker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.SEEKER_DIAMOND, false, false));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> NETHERITE_HEART_SEEKER = ITEMS.register("netherite_heart_seeker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.SEEKER_NETHERITE, false, true));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> IRON_HEART_STRIKER = ITEMS.register("iron_heart_striker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.STRIKER_IRON, true, false));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> DIAMOND_HEART_STRIKER = ITEMS.register("diamond_heart_striker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.STRIKER_DIAMOND, true, false));

    public static final DeferredItem<com.never_albert.vampirismadditions.item.MaterialVampireSwordItem> NETHERITE_HEART_STRIKER = ITEMS.register("netherite_heart_striker",
        () -> new com.never_albert.vampirismadditions.item.MaterialVampireSwordItem(com.never_albert.vampirismadditions.item.MaterialVampireSwordItem.STRIKER_NETHERITE, true, true));

    public static final DeferredItem<Item> POWER_INJECTION = ITEMS.register("power_injection",
        () -> new PowerInjectionItem(new Item.Properties()));

    public static final DeferredItem<Item> BLOOD_MOON_SEAL = ITEMS.register("blood_moon_seal",
        () -> new BloodMoonSealItem(new Item.Properties()));

    public static final DeferredItem<BlockItem> CHALICE_ITEM = ITEMS.register("chalice",
        () -> new BlockItem(ModBlocks.CHALICE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> END_ALTAR_PILLAR_ITEM = ITEMS.register("end_altar_pillar",
        () -> new BlockItem(ModBlocks.END_ALTAR_PILLAR.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> GILDED_IRON_BLOCK_ITEM = ITEMS.register("gilded_iron_block",
        () -> new BlockItem(ModBlocks.GILDED_IRON_BLOCK.get(), new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                super.appendHoverText(stack, context, tooltip, flag);
                tooltip.add(Component.translatable("tooltip.vampirism_additions.gilded_iron_block")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });

    public static final DeferredItem<BlockItem> GILDED_IRON_ALTAR_PILLAR_ITEM = ITEMS.register("gilded_iron_altar_pillar",
        () -> new BlockItem(ModBlocks.GILDED_IRON_ALTAR_PILLAR.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BLOOD_ALTAR_ITEM = ITEMS.register("blood_altar",
        () -> new BlockItem(ModBlocks.BLOOD_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<BlockItem> VAMPIRE_SOUL_LANTERN_ITEM = ITEMS.register("vampire_soul_lantern",
        () -> new BlockItem(ModBlocks.VAMPIRE_SOUL_LANTERN.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BLOOD_SIEVE_ITEM = ITEMS.register("blood_sieve",
        () -> new BlockItem(ModBlocks.BLOOD_SIEVE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BLOOD_HOURGLASS_ITEM = ITEMS.register("blood_hourglass",
        () -> new BlockItem(ModBlocks.BLOOD_HOURGLASS.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> BLOOD_INFUSER_ITEM = ITEMS.register("blood_infuser",
        () -> new BlockItem(ModBlocks.BLOOD_INFUSER.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> BLOOD_MIRROR_ITEM = ITEMS.register("blood_mirror",
        () -> new com.never_albert.vampirismadditions.item.BloodMirrorItem(ModBlocks.BLOOD_MIRROR.get(), new Item.Properties().rarity(Rarity.RARE).stacksTo(16)));

    public static final DeferredItem<BlockItem> DARK_WOOD_BLOOD_MIRROR_ITEM = ITEMS.register("dark_wood_blood_mirror",
        () -> new com.never_albert.vampirismadditions.item.BloodMirrorItem(ModBlocks.DARK_WOOD_BLOOD_MIRROR.get(), new Item.Properties().rarity(Rarity.RARE).stacksTo(16)));

    public static final DeferredItem<BlockItem> SEALED_CHEST_ITEM = ITEMS.register("sealed_chest",
        () -> new BlockItem(ModBlocks.SEALED_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<BlockItem> SILVER_TRAP_ITEM = ITEMS.register("silver_trap",
        () -> new BlockItem(ModBlocks.SILVER_TRAP.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> BLOOD_INFUSED_REFINED_IRON_BLOCK_ITEM = ITEMS.register("blood_infused_refined_iron_block",
        () -> new BlockItem(ModBlocks.BLOOD_INFUSED_REFINED_IRON_BLOCK.get(), new Item.Properties()));

    public static final DeferredItem<Item> DRACULA_SPAWN_EGG = ITEMS.register("dracula_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.DRACULA, 0x1A0005, 0x99001A, new Item.Properties()));

    public static final DeferredItem<Item> GHOST_SPAWN_EGG = ITEMS.register("ghost_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.GHOST, 0x263544, 0x8EC8D8, new Item.Properties()));

    public static final DeferredItem<Item> WEREWOLF_HUNTER_SPAWN_EGG = ITEMS.register("werewolf_hunter_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.WEREWOLF_HUNTER, 0x4A3A2C, 0x2CE6E6, new Item.Properties()) {
            @Override
            public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
                    if (!context.getLevel().isClientSide && context.getPlayer() != null) {
                        context.getPlayer().displayClientMessage(
                            Component.translatable("message.vampirism_additions.werewolf_hunter.requires_werewolves")
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                    return net.minecraft.world.InteractionResult.sidedSuccess(context.getLevel().isClientSide);
                }
                return super.useOn(context);
            }

            @Override
            public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,
                                                                              net.minecraft.world.entity.player.Player player,
                                                                              net.minecraft.world.InteractionHand hand) {
                if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
                    if (!level.isClientSide) {
                        player.displayClientMessage(
                            Component.translatable("message.vampirism_additions.werewolf_hunter.requires_werewolves")
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                    return net.minecraft.world.InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
                }
                return super.use(level, player, hand);
            }
        });

    public static final DeferredItem<Item> TASK_MASTER_VAMPIRE_SPAWN_EGG = ITEMS.register("task_master_vampire_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(de.teamlapen.vampirism.core.ModEntities.TASK_MASTER_VAMPIRE, 0x2B0912, 0xA8142E, new Item.Properties()));

    public static final DeferredItem<Item> TASK_MASTER_HUNTER_SPAWN_EGG = ITEMS.register("task_master_hunter_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(de.teamlapen.vampirism.core.ModEntities.TASK_MASTER_HUNTER, 0x1D2B44, 0x4A90D9, new Item.Properties()));

    @SuppressWarnings("unchecked")
    public static final DeferredItem<Item> TASK_MASTER_WEREWOLF_SPAWN_EGG = ITEMS.register("task_master_werewolf_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(
            () -> (net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>)
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("werewolves", "task_master_werewolf"))
                    .orElse(net.minecraft.world.entity.EntityType.WOLF),
            0x3A2416, 0xD48B28, new Item.Properties()) {
            @Override
            public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
                    if (!context.getLevel().isClientSide && context.getPlayer() != null) {
                        context.getPlayer().displayClientMessage(
                            Component.translatable("message.vampirism_additions.werewolf_representative.requires_werewolves")
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                    return net.minecraft.world.InteractionResult.sidedSuccess(context.getLevel().isClientSide);
                }
                return super.useOn(context);
            }

            @Override
            public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,
                                                                              net.minecraft.world.entity.player.Player player,
                                                                              net.minecraft.world.InteractionHand hand) {
                if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
                    if (!level.isClientSide) {
                        player.displayClientMessage(
                            Component.translatable("message.vampirism_additions.werewolf_representative.requires_werewolves")
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                    return net.minecraft.world.InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
                }
                return super.use(level, player, hand);
            }
        });

    public static final Map<DyeColor, DeferredItem<Item>> COLORED_VAMPIRE_CLOAKS = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            COLORED_VAMPIRE_CLOAKS.put(color, ITEMS.register("vampire_cloak_" + color.getName(),
                () -> new ColoredVampireCloakItem(color)));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.vampirism_additions"))
            .icon(() -> new ItemStack(LEECH_SWORD.get()))
            .displayItems((params, output) -> {
                output.accept(LEECH_SWORD.get());
                for (var sword : java.util.List.of(
                    IRON_HEART_SEEKER.get(), DIAMOND_HEART_SEEKER.get(), NETHERITE_HEART_SEEKER.get(),
                    IRON_HEART_STRIKER.get(), DIAMOND_HEART_STRIKER.get(), NETHERITE_HEART_STRIKER.get()
                )) {
                    output.accept(com.never_albert.vampirismadditions.item.PureLevel.pureBlood(sword, 0));
                    for (int p = 1; p <= 5; p++) {
                        output.accept(com.never_albert.vampirismadditions.item.PureLevel.pureBlood(sword, p), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
                    }
                }
                output.accept(WEAK_VAMPIRE_FANG.get());
                output.accept(PURE_BLOOD_5.get());
                output.accept(SOVEREIGN_BLOOD.get());
                output.accept(CRIMSON_SHARD.get());
                output.accept(BLOOD_BURGER.get());
                output.accept(BLOOD_BOTTLE_BUNDLE.get());
                output.accept(MOON_PEARL.get());
                output.accept(GOLDEN_HEART.get());
                output.accept(ENCHANTED_GOLDEN_HEART.get());
                for (var potion : java.util.List.of(
                    net.minecraft.world.item.alchemy.Potions.REGENERATION,
                    net.minecraft.world.item.alchemy.Potions.STRENGTH,
                    net.minecraft.world.item.alchemy.Potions.SWIFTNESS,
                    net.minecraft.world.item.alchemy.Potions.FIRE_RESISTANCE,
                    net.minecraft.world.item.alchemy.Potions.NIGHT_VISION,
                    net.minecraft.world.item.alchemy.Potions.INVISIBILITY
                )) {
                    ItemStack serum = new ItemStack(SERUM_INJECTION.get());
                    serum.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(potion));
                    output.accept(serum);
                }
                output.accept(POWER_INJECTION.get());
                output.accept(BLOOD_MOON_SEAL.get());
                output.accept(CHALICE_ITEM.get());
                output.accept(END_ALTAR_PILLAR_ITEM.get());
                output.accept(GILDED_IRON_BLOCK_ITEM.get());
                output.accept(GILDED_IRON_ALTAR_PILLAR_ITEM.get());
                output.accept(BLOOD_ALTAR_ITEM.get());
                output.accept(VAMPIRE_SOUL_LANTERN_ITEM.get());
                output.accept(BLOOD_HOURGLASS_ITEM.get());
                output.accept(BLOOD_MIRROR_ITEM.get());
                output.accept(DARK_WOOD_BLOOD_MIRROR_ITEM.get());
                output.accept(SEALED_CHEST_ITEM.get());
                output.accept(SILVER_TRAP_ITEM.get());
                output.accept(BLOOD_INFUSER_ITEM.get());
                output.accept(BLOOD_SIEVE_ITEM.get());
                output.accept(QUARREL_POUCH.get());
                output.accept(QUARREL_CLIP.get());
                output.accept(HEAVY_QUARREL_CLIP.get());
                output.accept(QUARREL_BLEEDING.get());
                output.accept(QUARREL_GARLIC.get());
                output.accept(SYRINGE_EMPTY.get());
                output.accept(SYRINGE_BLOOD.get());
                output.accept(FABRIC_FILTER.get());
                output.accept(HERITAGE_BOOK.get());
                for (var mat : java.util.List.of(
                    BLOOD_INFUSED_RAW_IRON.get(), BLOOD_INFUSED_RAW_GOLD.get(),
                    BLOOD_INFUSED_IRON_INGOT.get(), BLOOD_INFUSED_GOLD_INGOT.get(),
                    BLOOD_INFUSED_DIAMOND.get(), BLOOD_INFUSED_NETHERITE_INGOT.get()
                )) {
                    output.accept(com.never_albert.vampirismadditions.item.PureLevel.pureBlood(mat, 0));
                    for (int p = 1; p <= 5; p++) {
                        output.accept(com.never_albert.vampirismadditions.item.PureLevel.pureBlood(mat, p), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
                    }
                }
                output.accept(BLOOD_INFUSED_REFINED_IRON_BLOCK_ITEM.get());
                output.accept(DRACULA_SPAWN_EGG.get());
                output.accept(GHOST_SPAWN_EGG.get());
                output.accept(WEREWOLF_HUNTER_SPAWN_EGG.get());
                output.accept(TASK_MASTER_VAMPIRE_SPAWN_EGG.get());
                output.accept(TASK_MASTER_HUNTER_SPAWN_EGG.get());
                output.accept(TASK_MASTER_WEREWOLF_SPAWN_EGG.get());
                for (DeferredItem<Item> cloak : COLORED_VAMPIRE_CLOAKS.values()) {
                    output.accept(cloak.get());
                }
            })
            .build());

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
    }
}
