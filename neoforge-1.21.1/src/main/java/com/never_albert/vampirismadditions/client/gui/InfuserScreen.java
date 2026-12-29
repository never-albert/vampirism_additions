package com.never_albert.vampirismadditions.client.gui;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.menu.InfuserMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserScreen (NeoForge 1.21.1).
 */
public class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    public static final ResourceLocation BACKGROUND =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/container/infuser.png");
    public static final ResourceLocation BURN_PROGRESS_SPRITE =
        ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    public InfuserScreen(InfuserMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 181;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        int progressW = Mth.ceil(this.menu.getBurnProgress() * 24.0F);
        if (progressW > 0) {
            graphics.blitSprite(BURN_PROGRESS_SPRITE, 24, 16, 0, 0, this.leftPos + 117, this.topPos + 41, progressW, 16);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
