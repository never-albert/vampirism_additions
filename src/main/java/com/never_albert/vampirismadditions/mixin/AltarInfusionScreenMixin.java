package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.client.gui.screens.AltarInfusionScreen;
import de.teamlapen.vampirism.inventory.AltarInfusionMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AltarInfusionScreen.class, remap = false)
public abstract class AltarInfusionScreenMixin extends ItemCombinerScreen<AltarInfusionMenu> {
    protected AltarInfusionScreenMixin(AltarInfusionMenu menu, Inventory playerInventory, Component title, ResourceLocation menuResource) {
        super(menu, playerInventory, title, menuResource);
    }

    @Inject(method = "renderOnBoardingTooltips", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$showPureBlood6Tooltip(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.hoveredSlot == null || this.hoveredSlot.index != 0) return;
        var req = this.menu.getRequirement();
        if (req.isEmpty() || req.get().targetLevel() != 15) return;

        ItemStack stack = this.hoveredSlot.getItem();
        int have = stack.is(ModItems.PURE_BLOOD_5.get()) ? stack.getCount() : 0;
        int missing = req.get().pureBloodQuantity() - have;
        if (missing > 0) {
            Component bloodName = Component.translatable("item.vampirism_additions.pure_blood_5")
                .append(Component.literal(" (6/5)"));
            graphics.renderTooltip(this.font,
                Component.translatable("text.vampirism.altar_infusion.ritual_missing_items", missing, bloodName),
                mouseX, mouseY);
        }
        ci.cancel();
    }
}
