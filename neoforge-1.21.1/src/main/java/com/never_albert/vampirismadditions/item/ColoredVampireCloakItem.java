package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.core.ModArmorMaterials;
import de.teamlapen.vampirism.items.VampireClothingItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Backport of Vampirism 26.x 16-color Vampire Cloaks (NeoForge 1.21.1).
 */
public class ColoredVampireCloakItem extends VampireClothingItem {
    private final ResourceLocation armorTexture;

    public ColoredVampireCloakItem(DyeColor color) {
        super(ArmorItem.Type.CHESTPLATE, ModArmorMaterials.VAMPIRE_CLOAK_BLACK_RED);
        this.armorTexture = ResourceLocation.fromNamespaceAndPath(
            VampirismAdditions.MOD_ID,
            "textures/models/armor/vampire_cloak_" + color.getName() + "_layer_1.png"
        );
    }

    @Override
    public @Nullable ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return this.armorTexture;
    }
}
