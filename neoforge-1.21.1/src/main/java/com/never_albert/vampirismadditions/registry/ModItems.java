package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.item.PureBlood6Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(VampirismAdditions.MOD_ID);

    public static final DeferredItem<Item> LEECH_SWORD = ITEMS.register("leech_sword",
        () -> new LeechSwordItem(new Item.Properties()));

    public static final DeferredItem<Item> WEAK_VAMPIRE_FANG = ITEMS.register("weak_vampire_fang",
        () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> PURE_BLOOD_5 = ITEMS.register("pure_blood_5",
        () -> new PureBlood6Item(new Item.Properties()));

    public static final DeferredItem<BlockItem> CHALICE_ITEM = ITEMS.register("chalice",
        () -> new BlockItem(ModBlocks.CHALICE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(LEECH_SWORD);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(WEAK_VAMPIRE_FANG);
            event.accept(PURE_BLOOD_5);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(CHALICE_ITEM);
        }
    }
}
