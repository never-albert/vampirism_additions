package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.items.VampireClothingItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Backport of Vampirism 26.x 16-color Vampire Cloaks (Forge 1.20.1).
 */
public class ColoredVampireCloakItem extends VampireClothingItem {
    private final String armorTexturePath;

    public ColoredVampireCloakItem(DyeColor color) {
        super(ArmorItem.Type.CHESTPLATE);
        this.armorTexturePath = VampirismAdditions.MOD_ID + ":textures/models/armor/vampire_cloak_" + color.getName() + "_layer_1.png";
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return this.armorTexturePath;
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
                net.minecraft.world.entity.LivingEntity livingEntity,
                ItemStack itemStack,
                EquipmentSlot equipmentSlot,
                net.minecraft.client.model.HumanoidModel<?> original
            ) {
                return com.never_albert.vampirismadditions.client.model.ColoredCloakModel.getAdjustedInstance(original, livingEntity);
            }
        });
    }
}
