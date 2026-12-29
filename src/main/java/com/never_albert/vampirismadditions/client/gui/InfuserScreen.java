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

public class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
    public static final ResourceLocation BACKGROUND =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/container/infuser.png");
    public static final ResourceLocation FURNACE_GUI =
        ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");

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
            graphics.blit(FURNACE_GUI, this.leftPos + 117, this.topPos + 41, 176, 14, progressW, 17, 256, 256);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
