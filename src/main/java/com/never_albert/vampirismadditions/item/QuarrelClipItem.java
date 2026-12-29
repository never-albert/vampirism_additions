package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.items.IArrowContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 Quarrel Clip & Heavy Quarrel Clip (Forge 1.20.1).
 * Serves as an ammo clip/magazine for Tech Crossbows (16 normal bolts / 8 heavy vampire-killer bolts).
 */
public class QuarrelClipItem extends Item implements IArrowContainer {
    private final boolean heavy;

    public QuarrelClipItem(Properties properties, boolean heavy) {
        super(properties.stacksTo(16));
        this.heavy = heavy;
    }

    public boolean isHeavy() {
        return this.heavy;
    }

    public int getBoltCount() {
        return this.heavy ? 8 : 16;
    }

    public Item getBoltItem() {
        return this.heavy
            ? de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_VAMPIRE_KILLER.get()
            : de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_NORMAL.get();
    }

    public List<ItemStack> createAmmoList() {
        int count = getBoltCount();
        Item bolt = getBoltItem();
        List<ItemStack> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new ItemStack(bolt, 1));
        }
        return list;
    }

    @Override
    public @NotNull Collection<ItemStack> getArrows(@NotNull ItemStack container) {
        return createAmmoList();
    }

    @Override
    public boolean addArrow(@NotNull ItemStack container, @NotNull ItemStack arrow) {
        return false;
    }

    @Override
    public void addArrows(@NotNull ItemStack container, @NotNull Collection<ItemStack> arrows) {}

    @Override
    public @NotNull Collection<ItemStack> getAndRemoveArrows(@NotNull ItemStack container) {
        List<ItemStack> list = createAmmoList();
        container.shrink(1);
        return list;
    }

    @Override
    public void removeArrows(@NotNull ItemStack container) {}

    @Override
    public boolean removeArrow(@NotNull ItemStack container, @NotNull ItemStack arrow) {
        return false;
    }

    @Override
    public boolean isDiscardedOnUse(@NotNull ItemStack container) {
        return true;
    }

    @Override
    public int getMaxArrows(@NotNull ItemStack container) {
        return getBoltCount();
    }

    @Override
    public boolean canBeRefilled(@NotNull ItemStack container) {
        return false;
    }

    @Override
    public boolean canContainArrow(@NotNull ItemStack container, @NotNull ItemStack arrow) {
        return false;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.heavy
            ? "tooltip.vampirism_additions.heavy_quarrel_clip"
            : "tooltip.vampirism_additions.quarrel_clip")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
