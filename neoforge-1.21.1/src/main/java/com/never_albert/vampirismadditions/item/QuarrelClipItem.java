package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Quarrel Clip & Heavy Quarrel Clip (NeoForge 1.21.1).
 * Right-click to rapidly load 8 bolts into your Quarrel Pouch (if carried) or inventory.
 */
public class QuarrelClipItem extends Item {
    private final boolean heavy;

    public QuarrelClipItem(Properties properties, boolean heavy) {
        super(properties.stacksTo(16));
        this.heavy = heavy;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            Item boltItem = this.heavy
                ? de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_VAMPIRE_KILLER.get()
                : de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_NORMAL.get();
            ItemStack bolts = new ItemStack(boltItem, 8);

            // Try loading directly into any Quarrel Pouch in inventory first
            for (int i = 0; i < player.getInventory().getContainerSize() && !bolts.isEmpty(); i++) {
                ItemStack inv = player.getInventory().getItem(i);
                if (inv.is(ModItems.QUARREL_POUCH.get())) {
                    QuarrelPouchItem.tryInsert(inv, bolts, level.registryAccess());
                }
            }
            if (!bolts.isEmpty() && !player.getInventory().add(bolts)) {
                player.drop(bolts, false);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.9F, this.heavy ? 0.85F : 1.15F);
            player.getCooldowns().addCooldown(this, 6);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.heavy
            ? "tooltip.vampirism_additions.heavy_quarrel_clip"
            : "tooltip.vampirism_additions.quarrel_clip")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
