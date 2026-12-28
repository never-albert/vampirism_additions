package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.items.IVampirismCrossbow;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
        DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, VampirismAdditions.MOD_ID);

    public static final RegistryObject<Enchantment> PRECISION = ENCHANTMENTS.register("precision",
        () -> new Enchantment(Enchantment.Rarity.RARE, EnchantmentCategory.CROSSBOW, new EquipmentSlot[]{EquipmentSlot.MAINHAND}) {
            @Override
            public int getMaxLevel() {
                return 3;
            }

            @Override
            public int getMinCost(int level) {
                return 20 + (level - 1) * 9;
            }

            @Override
            public int getMaxCost(int level) {
                return 65 + (level - 1) * 9;
            }

            @Override
            public boolean canEnchant(ItemStack stack) {
                return stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof IVampirismCrossbow;
            }
        });

    public static void register(IEventBus modEventBus) {
        ENCHANTMENTS.register(modEventBus);
    }
}
