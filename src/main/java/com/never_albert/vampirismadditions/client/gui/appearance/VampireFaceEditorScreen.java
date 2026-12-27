package com.never_albert.vampirismadditions.client.gui.appearance;

import com.never_albert.vampirismadditions.capability.FaceCustomizationData;
import com.never_albert.vampirismadditions.capability.FaceCustomizationProvider;
import com.never_albert.vampirismadditions.network.ModNetwork;
import de.teamlapen.vampirism.REFERENCE;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.entity.player.VampirismPlayerAttributes;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.network.ServerboundAppearancePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 26.1.2 VampireFaceEditorScreen for Forge 1.20.1.
 */
public class VampireFaceEditorScreen extends ModernAppearanceScreen<Player> {
    private static final Component NAME = Component.translatable("gui.vampirism_additions.appearance.face_editor");
    private static final int CELL = 8;
    private static final int GRID_SIZE = CELL * VampireFaceOverlay.FACE_SIZE;
    private static final int MARKER_COLOR = 0xFFFF3333;
    private static final int FACE_COLOR = 0xFF9C7A5B;
    private static final int CONTROLS_WIDTH = 120;
    private static final int COLUMN_HEIGHT = 110;
    private static final int COLUMN_SPACING = 8;
    private static final int HINT_WIDTH = 260;
    private static final int HINT_MAX_ROWS = 2;

    private final boolean editingEyes;
    private int eyeType;
    private int fangType;
    private boolean glowingEyes;
    private boolean titleGender;
    private int eyePosition;
    private int fangPosition;
    private boolean hideEyes;
    private boolean hideFangs;
    @Nullable
    private Button typeCycleButton;

    public VampireFaceEditorScreen(@Nullable Screen backScreen, boolean editingEyes) {
        super(NAME, Minecraft.getInstance().player, backScreen);
        this.editingEyes = editingEyes;
    }

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            var vampAtt = VampirismPlayerAttributes.get(player).getVampSpecial();
            this.eyeType = vampAtt.eyeType;
            this.fangType = vampAtt.fangType;
            this.glowingEyes = vampAtt.glowingEyes;
            this.titleGender = FactionPlayerHandler.getOpt(player)
                .map(FactionPlayerHandler::useFemaleLordTitle)
                .orElse(false);

            FaceCustomizationData face = FaceCustomizationProvider.getOrDefault(player);
            this.eyePosition = face.getEyePosition();
            this.fangPosition = face.getFangPosition();
            this.hideEyes = face.isHideEyes();
            this.hideFangs = face.isHideFangs();
        }
        super.init();
    }

    @Override
    public void removed() {
        if (this.entity != null) {
            VampirismMod.dispatcher.sendToServer(new ServerboundAppearancePacket(
                this.entity.getId(), "", fangType, eyeType, glowingEyes ? 1 : 0, titleGender ? 1 : 0
            ));
            ModNetwork.CHANNEL.sendToServer(new ModNetwork.SetFaceCustomizationPacket(
                eyePosition, fangPosition, hideEyes, hideFangs
            ));
        }
        super.removed();
    }

    @Override
    @NotNull
    protected LayoutElement createLayout() {
        net.minecraft.client.gui.layouts.GridLayout columns = new net.minecraft.client.gui.layouts.GridLayout().columnSpacing(COLUMN_SPACING);
        columns.addChild(createControlsColumn(), 0, 0);
        columns.addChild(createFaceColumn(), 0, 1);
        return columns;
    }

    private LayoutElement createControlsColumn() {
        FrameLayout frame = new FrameLayout(CONTROLS_WIDTH, COLUMN_HEIGHT);
        frame.defaultChildLayoutSetting().alignHorizontallyLeft().alignVerticallyTop();

        net.minecraft.client.gui.layouts.GridLayout controls = frame.addChild(new net.minecraft.client.gui.layouts.GridLayout().rowSpacing(4));
        net.minecraft.client.gui.layouts.GridLayout.RowHelper rows = controls.createRowHelper(1);

        net.minecraft.client.gui.layouts.GridLayout modeButtons = rows.addChild(new net.minecraft.client.gui.layouts.GridLayout());
        modeButtons.addChild(modeButton(true), 0, 0);
        modeButtons.addChild(modeButton(false), 0, 1);

        this.typeCycleButton = rows.addChild(Button.builder(currentTypeLabel(), btn -> cycleType())
            .bounds(0, 0, CONTROLS_WIDTH, 20).build());

        rows.addChild(Button.builder(
            Component.translatable("gui.vampirism_additions.appearance.reset_position"),
            btn -> resetPosition()
        ).bounds(0, 0, CONTROLS_WIDTH, 20).build());

        if (this.editingEyes) {
            rows.addChild(new Checkbox(0, 0, CONTROLS_WIDTH, 20, Component.translatable("gui.vampirism.appearance.glowing_eye"), this.glowingEyes) {
                @Override
                public void onPress() {
                    super.onPress();
                    glowingEyes = this.selected();
                    VampirePlayer.getOpt(entity).ifPresent(v -> v.setGlowingEyes(glowingEyes));
                }
            });
        }

        return frame;
    }

    private Button modeButton(boolean eyes) {
        Component label = Component.translatable(eyes ? "gui.vampirism_additions.appearance.edit_eyes" : "gui.vampirism_additions.appearance.edit_fangs");
        Button button = Button.builder(label, btn -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new VampireFaceEditorScreen(this.backScreen, eyes));
            }
        }).bounds(0, 0, CONTROLS_WIDTH / 2, 20).build();
        button.active = (eyes != this.editingEyes);
        return button;
    }

    private LayoutElement createFaceColumn() {
        FrameLayout frame = new FrameLayout(GRID_SIZE, COLUMN_HEIGHT);
        frame.defaultChildLayoutSetting().alignHorizontallyCenter().alignVerticallyTop();
        frame.addChild(new FaceGridWidget());
        return frame;
    }

    @Override
    protected int entityPreviewWidth() { return 60; }

    @Override
    protected LayoutElement createFooter() {
        FrameLayout frame = new FrameLayout(HINT_WIDTH, HINT_MAX_ROWS * this.font.lineHeight);
        frame.addChild(new MultiLineTextWidget(
            Component.translatable(this.editingEyes ? "gui.vampirism_additions.appearance.position_eyes" : "gui.vampirism_additions.appearance.position_fangs"),
            this.font
        ).setMaxWidth(HINT_WIDTH).setMaxRows(HINT_MAX_ROWS).setCentered(true));
        return frame;
    }

    private Component currentTypeLabel() {
        if (this.editingEyes) {
            if (this.hideEyes) return Component.translatable("gui.vampirism_additions.appearance.no_eyes");
            return Component.translatable("gui.vampirism.appearance.eye").append(" " + (this.eyeType + 1));
        } else {
            if (this.hideFangs) return Component.translatable("gui.vampirism_additions.appearance.no_fangs");
            return Component.translatable("gui.vampirism.appearance.fang").append(" " + (this.fangType + 1));
        }
    }

    private void cycleType() {
        FaceCustomizationProvider.get(this.entity).ifPresent(face -> {
            if (this.editingEyes) {
                if (this.hideEyes) {
                    this.hideEyes = false;
                    this.eyeType = 0;
                } else if (this.eyeType + 1 >= REFERENCE.EYE_TYPE_COUNT) {
                    this.hideEyes = true;
                } else {
                    this.eyeType++;
                }
                face.setHideEyes(this.hideEyes);
                VampirePlayer.getOpt(this.entity).ifPresent(v -> v.setEyeType(this.eyeType));
            } else {
                if (this.hideFangs) {
                    this.hideFangs = false;
                    this.fangType = 0;
                } else if (this.fangType + 1 >= REFERENCE.FANG_TYPE_COUNT) {
                    this.hideFangs = true;
                } else {
                    this.fangType++;
                }
                face.setHideFangs(this.hideFangs);
                VampirePlayer.getOpt(this.entity).ifPresent(v -> v.setFangType(this.fangType));
            }
            if (this.typeCycleButton != null) {
                this.typeCycleButton.setMessage(currentTypeLabel());
            }
        });
    }

    private void resetPosition() {
        FaceCustomizationProvider.get(this.entity).ifPresent(face -> {
            if (this.editingEyes) {
                this.eyePosition = FaceCustomizationData.DEFAULT_POSITION;
                face.setEyePosition(this.eyePosition);
            } else {
                this.fangPosition = FaceCustomizationData.DEFAULT_POSITION;
                face.setFangPosition(this.fangPosition);
            }
        });
    }

    private ResourceLocation textureForCurrent() {
        if (this.editingEyes) {
            int idx = Math.max(0, Math.min(this.eyeType, REFERENCE.EYE_TYPE_COUNT - 1));
            return new ResourceLocation(REFERENCE.MODID, "textures/entity/vanilla/eyes" + idx + ".png");
        } else {
            int idx = Math.max(0, Math.min(this.fangType, REFERENCE.FANG_TYPE_COUNT - 1));
            return new ResourceLocation(REFERENCE.MODID, "textures/entity/vanilla/fangs" + idx + ".png");
        }
    }

    private void placeFeature(int cellX, int cellY) {
        FaceCustomizationProvider.get(this.entity).ifPresent(face -> {
            if (this.editingEyes && this.hideEyes) {
                this.hideEyes = false;
                face.setHideEyes(false);
                if (this.typeCycleButton != null) this.typeCycleButton.setMessage(currentTypeLabel());
            } else if (!this.editingEyes && this.hideFangs) {
                this.hideFangs = false;
                face.setHideFangs(false);
                if (this.typeCycleButton != null) this.typeCycleButton.setMessage(currentTypeLabel());
            }
            int position = VampireFaceOverlay.positionAt(textureForCurrent(), this.editingEyes, cellX, cellY);
            if (this.editingEyes) {
                this.eyePosition = position;
                face.setEyePosition(position);
            } else {
                this.fangPosition = position;
                face.setFangPosition(position);
            }
        });
    }

    @Nullable
    private ResourceLocation skinTexture() {
        if (this.entity instanceof AbstractClientPlayer clientPlayer) {
            return clientPlayer.getSkinTextureLocation();
        }
        return null;
    }

    private class FaceGridWidget extends AbstractWidget {
        private boolean dragging;

        FaceGridWidget() {
            super(0, 0, GRID_SIZE, GRID_SIZE, Component.empty());
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            ResourceLocation skin = skinTexture();
            boolean hidden = editingEyes ? hideEyes : hideFangs;
            int position = editingEyes ? eyePosition : fangPosition;

            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(CELL, CELL, 1.0F);
            if (skin != null) {
                graphics.blit(skin, 0, 0, VampireFaceOverlay.FACE_U, VampireFaceOverlay.FACE_V,
                    VampireFaceOverlay.FACE_SIZE, VampireFaceOverlay.FACE_SIZE,
                    VampireFaceOverlay.TEXTURE_SIZE, VampireFaceOverlay.TEXTURE_SIZE);
            } else {
                graphics.fill(0, 0, VampireFaceOverlay.FACE_SIZE, VampireFaceOverlay.FACE_SIZE, FACE_COLOR);
            }

            List<VampireFaceOverlay.Sprite> sprites = null;
            if (!hidden) {
                ResourceLocation texture = textureForCurrent();
                sprites = position >= 0
                    ? VampireFaceOverlay.sprites(texture, editingEyes, position)
                    : VampireFaceOverlay.defaultSprites(texture, editingEyes);
                if (sprites != null) {
                    for (VampireFaceOverlay.Sprite sprite : sprites) {
                        var src = sprite.source();
                        graphics.blit(texture, sprite.x(), sprite.y(),
                            VampireFaceOverlay.FACE_U + src.x(), VampireFaceOverlay.FACE_V + src.y(),
                            src.width(), src.height(),
                            VampireFaceOverlay.TEXTURE_SIZE, VampireFaceOverlay.TEXTURE_SIZE);
                    }
                }
            }
            graphics.pose().popPose();

            for (int i = 0; i <= VampireFaceOverlay.FACE_SIZE; i++) {
                graphics.fill(x + i * CELL, y, x + i * CELL + 1, y + GRID_SIZE, 0x66404040);
                graphics.fill(x, y + i * CELL, x + GRID_SIZE, y + i * CELL + 1, 0x66404040);
            }

            if (sprites != null && position >= 0 && !hidden) {
                for (VampireFaceOverlay.Sprite sprite : sprites) {
                    drawOutline(graphics, x + sprite.x() * CELL, y + sprite.y() * CELL,
                        sprite.source().width() * CELL, sprite.source().height() * CELL);
                }
            }
        }

        private void drawOutline(GuiGraphics graphics, int x, int y, int width, int height) {
            graphics.fill(x, y, x + width, y + 1, MARKER_COLOR);
            graphics.fill(x, y + height - 1, x + width, y + height, MARKER_COLOR);
            graphics.fill(x, y, x + 1, y + height, MARKER_COLOR);
            graphics.fill(x + width - 1, y, x + width, y + height, MARKER_COLOR);
        }

        private boolean isInside(double mouseX, double mouseY) {
            return mouseX >= getX() && mouseX < getX() + GRID_SIZE && mouseY >= getY() && mouseY < getY() + GRID_SIZE;
        }

        private void place(double mouseX, double mouseY) {
            int cellX = Math.max(0, Math.min(VampireFaceOverlay.FACE_SIZE - 1, (int) Math.floor((mouseX - getX()) / CELL)));
            int cellY = Math.max(0, Math.min(VampireFaceOverlay.FACE_SIZE - 1, (int) Math.floor((mouseY - getY()) / CELL)));
            placeFeature(cellX, cellY);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!this.active || !this.visible || !isInside(mouseX, mouseY)) return false;
            this.dragging = true;
            place(mouseX, mouseY);
            return true;
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (!this.dragging) return false;
            place(mouseX, mouseY);
            return true;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (!this.dragging) return false;
            this.dragging = false;
            return true;
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {}
    }
}
