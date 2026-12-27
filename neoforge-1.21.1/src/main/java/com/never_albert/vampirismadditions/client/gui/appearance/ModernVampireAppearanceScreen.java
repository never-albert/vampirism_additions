package com.never_albert.vampirismadditions.client.gui.appearance;

import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.FaceCustomizationData;
import com.never_albert.vampirismadditions.capability.WingStyle;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.entity.player.VampirismPlayerAttributes;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.network.ServerboundAppearancePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of Vampirism 26.1.2 VampirePlayerAppearanceScreen for NeoForge 1.21.1.
 */
public class ModernVampireAppearanceScreen extends ModernAppearanceScreen<Player> {
    private static final Component NAME = Component.translatable("gui.vampirism.appearance");
    private static final Component TITLES_HEADER = Component.translatable("gui.vampirism_additions.appearance.title_table");
    private static final Component DEFAULT_COL = Component.translatable("gui.vampirism_additions.appearance.title_default").withStyle(ChatFormatting.GRAY, ChatFormatting.UNDERLINE);
    private static final Component FEMALE_COL = Component.translatable("gui.vampirism_additions.appearance.title_female").withStyle(ChatFormatting.GRAY, ChatFormatting.UNDERLINE);

    private int fangType;
    private int eyeType;
    private boolean glowingEyes;
    private boolean titleGender;
    @Nullable
    private Checkbox titleGenderBox;
    @Nullable
    private Button wingStyleButton;

    public ModernVampireAppearanceScreen(@Nullable Screen backScreen) {
        super(NAME, Minecraft.getInstance().player, backScreen);
    }

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            VampirismPlayerAttributes attrs = VampirismPlayerAttributes.get(player);
            var vampAtt = attrs.getVampSpecial();
            this.fangType = vampAtt.fangType;
            this.eyeType = vampAtt.eyeType;
            this.glowingEyes = vampAtt.glowingEyes;
            this.titleGender = FactionPlayerHandler.getOpt(player)
                .map(h -> h.titleGender() == de.teamlapen.vampirism.api.entity.factions.IPlayableFaction.TitleGender.FEMALE)
                .orElse(false);
        }
        super.init();
    }

    @Override
    public void removed() {
        if (this.entity != null) {
            PacketDistributor.sendToServer(new ServerboundAppearancePacket(
                this.entity.getId(), "", fangType, eyeType, glowingEyes ? 1 : 0, titleGender ? 1 : 0
            ));
            FaceCustomizationData face = ModAttachments.getFaceCustomization(this.entity);
            PacketDistributor.sendToServer(new ModNetwork.SetFaceCustomizationPacket(
                face.getEyePosition(), face.getFangPosition(), face.isHideEyes(), face.isHideFangs()
            ));
        }
        super.removed();
    }

    @Override
    @NotNull
    protected LayoutElement createLayout() {
        LinearLayout vertical = LinearLayout.vertical().spacing(4);

        vertical.addChild(Button.builder(
            Component.translatable("gui.vampirism_additions.appearance.face_editor"),
            btn -> {
                if (this.minecraft != null) {
                    this.minecraft.setScreen(new VampireFaceEditorScreen(this, true));
                }
            }
        ).bounds(0, 0, 128, 20).build());

        Player player = Minecraft.getInstance().player;
        if (player != null && BatWingsData.hasSkill(player)) {
            BatWingsData wings = ModAttachments.getBatWings(player);
            this.wingStyleButton = vertical.addChild(Button.builder(
                wingStyleLabel(wings.getWingStyle()),
                btn -> {
                    WingStyle[] styles = WingStyle.values();
                    WingStyle next = styles[(wings.getWingStyle().ordinal() + 1) % styles.length];
                    wings.setWingStyle(next);
                    btn.setMessage(wingStyleLabel(next));
                    PacketDistributor.sendToServer(new ModNetwork.SetWingStylePacket(next.ordinal()));
                }
            ).bounds(0, 0, 128, 20).build());
        }

        this.titleGenderBox = vertical.addChild(
            Checkbox.builder(Component.translatable("gui.vampirism.appearance.title_gender"), this.font)
                .selected(this.titleGender)
                .onValueChange((box, selected) -> {
                    this.titleGender = selected;
                    FactionPlayerHandler.getOpt(this.entity).ifPresent(h -> h.setTitleGender(selected));
                })
                .build()
        );

        return vertical;
    }

    private Component wingStyleLabel(WingStyle style) {
        return Component.translatable("gui.vampirism_additions.appearance.wings", style.ordinal() + 1);
    }

    @Override
    protected void renderOverlay(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.titleGenderBox != null && this.titleGenderBox.isHovered()) {
            LordTitlesTooltipComponent table = new LordTitlesTooltipComponent(buildTitles(), this.titleGender);
            int headerH = this.font.lineHeight + 2;
            int totalW = Math.max(this.font.width(TITLES_HEADER), table.getWidth(this.font));
            int totalH = headerH + table.getHeight();
            org.joml.Vector2ic pos = DefaultTooltipPositioner.INSTANCE.positionTooltip(this.width, this.height, mouseX, mouseY, totalW, totalH);
            int tx = pos.x();
            int ty = pos.y();
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil.renderTooltipBackground(graphics, tx, ty, totalW, totalH, 0);
            graphics.drawString(this.font, TITLES_HEADER, tx, ty, 0xFFFFFFFF, true);
            table.renderText(this.font, tx, ty + headerH, graphics.pose().last().pose(), graphics.bufferSource());
            graphics.flush();
            graphics.pose().popPose();
        }
    }

    private record TitlesTable(List<Component> male, List<Component> female, int currentLevel) {}

    private TitlesTable buildTitles() {
        List<Component> male = List.of(
            Component.translatable("text.vampirism.lord_title.vampire.male.1"),
            Component.translatable("text.vampirism.lord_title.vampire.male.2"),
            Component.translatable("text.vampirism.lord_title.vampire.male.3"),
            Component.translatable("text.vampirism.lord_title.vampire.male.4"),
            Component.translatable("text.vampirism.lord_title.vampire.male.5")
        );
        List<Component> female = List.of(
            Component.translatable("text.vampirism.lord_title.vampire.female.1"),
            Component.translatable("text.vampirism.lord_title.vampire.female.2"),
            Component.translatable("text.vampirism.lord_title.vampire.female.3"),
            Component.translatable("text.vampirism.lord_title.vampire.female.4"),
            Component.translatable("text.vampirism.lord_title.vampire.female.5")
        );
        int level = FactionPlayerHandler.getOpt(this.entity).map(FactionPlayerHandler::getLordLevel).orElse(0);
        return new TitlesTable(male, female, level);
    }

    private static class LordTitlesTooltipComponent implements ClientTooltipComponent {
        private static final int ROW_HEIGHT = 10;
        private static final int COLUMN_GAP = 12;
        private static final int TEXT_COLOR = 0xFFFFFFFF;
        private static final int CURRENT_COLOR = 0xFFFFFF55;

        private final TitlesTable table;
        private final boolean female;

        LordTitlesTooltipComponent(TitlesTable table, boolean female) {
            this.table = table;
            this.female = female;
        }

        @Override
        public int getHeight() {
            return (rows() + 1) * ROW_HEIGHT;
        }

        @Override
        public int getWidth(@NotNull Font font) {
            return colWidth(font, DEFAULT_COL, table.male) + COLUMN_GAP + colWidth(font, FEMALE_COL, table.female);
        }

        @Override
        public void renderText(@NotNull Font font, int x, int y, @NotNull org.joml.Matrix4f matrix, @NotNull net.minecraft.client.renderer.MultiBufferSource.BufferSource buffer) {
            int col2 = x + colWidth(font, DEFAULT_COL, table.male) + COLUMN_GAP;
            font.drawInBatch(DEFAULT_COL, x, y, TEXT_COLOR, true, matrix, buffer, Font.DisplayMode.NORMAL, 0, 15728880);
            font.drawInBatch(FEMALE_COL, col2, y, TEXT_COLOR, true, matrix, buffer, Font.DisplayMode.NORMAL, 0, 15728880);
            for (int i = 0; i < rows(); i++) {
                int ry = y + (i + 1) * ROW_HEIGHT;
                boolean current = (i + 1) == table.currentLevel;
                font.drawInBatch(table.male.get(i), x, ry, current && !female ? CURRENT_COLOR : TEXT_COLOR, true, matrix, buffer, Font.DisplayMode.NORMAL, 0, 15728880);
                font.drawInBatch(table.female.get(i), col2, ry, current && female ? CURRENT_COLOR : TEXT_COLOR, true, matrix, buffer, Font.DisplayMode.NORMAL, 0, 15728880);
            }
        }

        private int rows() {
            return Math.min(table.male.size(), table.female.size());
        }

        private static int colWidth(Font font, Component header, List<Component> items) {
            int w = font.width(header);
            for (Component c : items) {
                w = Math.max(w, font.width(c));
            }
            return w;
        }
    }
}
