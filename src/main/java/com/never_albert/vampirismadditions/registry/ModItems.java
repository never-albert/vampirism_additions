package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.item.PitchforkItem;
import com.never_albert.vampirismadditions.item.PureBlood6Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, VampirismAdditions.MOD_ID);

    public static final RegistryObject<Item> LEECH_SWORD = ITEMS.register("leech_sword",
        () -> new LeechSwordItem(new Item.Properties()));

    public static final RegistryObject<Item> PITCHFORK = ITEMS.register("pitchfork",
        () -> new PitchforkItem(new Item.Properties()));

    public static final RegistryObject<Item> WEAK_VAMPIRE_FANG = ITEMS.register("weak_vampire_fang",
        () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PURE_BLOOD_5 = ITEMS.register("pure_blood_5",
        () -> new PureBlood6Item(new Item.Properties()));

    public static final RegistryObject<Item> SOVEREIGN_BLOOD = ITEMS.register("sovereign_blood",
        () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> RITUAL_KNIFE_SEEKING = ITEMS.register("ritual_knife_seeking",
        () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RITUAL_KNIFE_PASSAGE = ITEMS.register("ritual_knife_passage",
        () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RITUAL_KNIFE_ANCHORING = ITEMS.register("ritual_knife_anchoring",
        () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> VELMORRA_ALTAR_ITEM = ITEMS.register("velmorra_altar",
        () -> new BlockItem(ModBlocks.VELMORRA_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CHALICE_ITEM = ITEMS.register("chalice",
        () -> new BlockItem(ModBlocks.CHALICE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(LEECH_SWORD);
            event.accept(PITCHFORK);
            event.accept(RITUAL_KNIFE_SEEKING);
            event.accept(RITUAL_KNIFE_PASSAGE);
            event.accept(RITUAL_KNIFE_ANCHORING);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(WEAK_VAMPIRE_FANG);
            event.accept(PURE_BLOOD_5);
            event.accept(SOVEREIGN_BLOOD);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(VELMORRA_ALTAR_ITEM);
            event.accept(CHALICE_ITEM);
        }
    }
}
