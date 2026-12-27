package com.never_albert.vampirismadditions.client.gui.appearance;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of Vampirism 26.1.2 faction AppearanceScreen layout for NeoForge 1.21.1.
 */
public abstract class ModernAppearanceScreen<T extends LivingEntity> extends Screen {
    private static final ResourceLocation BACKGROUND =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "background/appearance_default");

    protected final T entity;
    @Nullable
    protected final Screen backScreen;
    protected GridLayout layout = new GridLayout();
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    protected ModernAppearanceScreen(@NotNull Component title, T entity, @Nullable Screen backScreen) {
        super(title);
        this.entity = entity;
        this.backScreen = backScreen;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.layout = new GridLayout();

        GridLayout inner = this.layout.addChild(new GridLayout(), 0, 0);
        inner.rowSpacing(4);
        StringWidget titleWidget = new StringWidget(this.title, this.font);
        titleWidget.setColor(0x404040);
        inner.addChild(titleWidget, 0, 0, 1, 2,
            inner.newCellSettings().paddingLeft(8).paddingTop(8));

        inner.addChild(createLayout(), 1, 0,
            inner.newCellSettings().alignHorizontallyCenter().padding(8));
        inner.addChild(new EntityPreviewWidget(entityPreviewWidth(), 110), 1, 1,
            inner.newCellSettings().alignHorizontallyCenter().padding(8));

        LayoutElement footer = createFooter();
        if (footer != null) {
            inner.addChild(footer, 2, 0, 1, 2,
                inner.newCellSettings().alignHorizontallyCenter().paddingHorizontal(8));
        }

        GridLayout buttons = inner.addChild(new GridLayout(), 3, 0, 1, 2,
            inner.newCellSettings().alignHorizontallyCenter().padding(6));
        buttons.columnSpacing(50);
        buttons.addChild(Button.builder(Component.translatable("gui.back"), btn -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(this.backScreen);
            }
        }).bounds(0, 0, 80, 20).build(), 0, 0, buttons.newCellSettings().alignHorizontallyCenter());
        buttons.addChild(Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
            .bounds(0, 0, 80, 20).build(), 0, 1, buttons.newCellSettings().alignHorizontallyCenter());

        this.layout.arrangeElements();
        this.panelW = this.layout.getWidth();
        this.panelH = this.layout.getHeight();
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        FrameLayout.centerInRectangle(this.layout, this.panelX, this.panelY, this.panelW, this.panelH);
        this.layout.visitWidgets(this::addRenderableWidget);
    }

    @Override
    protected void rebuildWidgets() {
        this.init();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(BACKGROUND, this.panelX, this.panelY, this.panelW, this.panelH);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderOverlay(graphics, mouseX, mouseY, partialTick);
    }

    protected void renderOverlay(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    @NotNull
    protected abstract LayoutElement createLayout();

    protected int entityPreviewWidth() {
        return 100;
    }

    @Nullable
    protected LayoutElement createFooter() {
        return null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class EntityPreviewWidget extends AbstractWidget {
        EntityPreviewWidget(int width, int height) {
            super(0, 0, width, height, Component.empty());
            this.active = false;
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x1 = this.getX();
            int y1 = this.getY();
            int x2 = x1 + this.getWidth();
            int y2 = y1 + this.getHeight();
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x1, y1, x2, y2, 46, 0.0625F, mouseX, mouseY, entity);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {}
    }
}
