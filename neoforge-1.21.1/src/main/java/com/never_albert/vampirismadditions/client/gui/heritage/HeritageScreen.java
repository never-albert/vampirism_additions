package com.never_albert.vampirismadditions.client.gui.heritage;

import com.mojang.math.Axis;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.heritage.HeritageName;
import com.never_albert.vampirismadditions.network.ModNetwork;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Full interactive backport of Vampirism 2.0 HeritageScreen (NeoForge 1.21.1).
 * Features pannable/zoomable parchment canvas, clean/stained/torn paper tile variants,
 * wooden portraits, player skins, custom lore faces, lost-history torn bands, ink blots & zalgo titles/tooltips,
 * chronological Roman-numeral heritage switching, and lectern Take Book support.
 */
public class HeritageScreen extends Screen {
    private static final int SCREEN_WIDTH = 252;
    private static final int SCREEN_HEIGHT = 219;
    private static final int CONTENT_WIDTH = SCREEN_WIDTH - 18;
    private static final int CONTENT_HEIGHT = SCREEN_HEIGHT - 46;
    private static final int CONTENT_TOP_PADDING = 20;
    private static final int NODE_SIZE = 26;
    private static final int NODE_GAP = 10;
    private static final int ROW_HEIGHT = 60;
    private static final int LOST_HISTORY_HEIGHT = 32;
    private static final double MIN_ZOOM = 0.25;
    private static final double MAX_ZOOM = 2.0;
    private static final int HERITAGE_NUMBER_WIDTH = 40;
    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    private static final ResourceLocation WINDOW_LOCATION =
        ResourceLocation.fromNamespaceAndPath("vampirism", "textures/gui/skills/window.png");
    private static final List<PageTexture> CURRENT_PAGE_TEXTURES = List.of(
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_clean.png"), 80),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_small.png"), 10),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_big.png"), 6),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_lines.png"), 3),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_blood.png"), 1)
    );
    private static final List<PageTexture> PREVIOUS_PAGE_TEXTURES = List.of(
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_clean.png"), 60),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_small.png"), 16),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_big.png"), 14),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_stain_lines.png"), 5),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_hole_big.png"), 1),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_hole_slash.png"), 2),
        new PageTexture(tex("textures/gui/sprites/container/heritage_screen/page_hole_small.png"), 2)
    );
    private static final int CURRENT_PAGE_WEIGHT = CURRENT_PAGE_TEXTURES.stream().mapToInt(PageTexture::weight).sum();
    private static final int PREVIOUS_PAGE_WEIGHT = PREVIOUS_PAGE_TEXTURES.stream().mapToInt(PageTexture::weight).sum();
    private static final ResourceLocation LOST_HISTORY_TEXTURE =
        tex("textures/gui/sprites/container/heritage_screen/rip.png");
    private static final List<ResourceLocation> HERITAGE_FRAMES = List.of(
        tex("textures/gui/sprites/container/heritage_screen/heritage_frame_dark_oak.png"),
        tex("textures/gui/sprites/container/heritage_screen/heritage_frame_oak.png"),
        tex("textures/gui/sprites/container/heritage_screen/heritage_frame_spruce.png")
    );
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Component DEFAULT_TITLE = Component.translatable("gui.vampirism_additions.heritage.title");
    private static final String TITLE_OF_KEY = "gui.vampirism_additions.heritage.title_of";
    private static final String TITLE_NAME_PLACEHOLDER = "\uE000";

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, path);
    }

    private final @Nullable Screen backScreen;
    private final @Nullable String targetName;
    private final @Nullable BlockPos lecternPos;
    private boolean canTakeBook;
    private @Nullable Button takeBookButton;
    private @Nullable ModNetwork.HeritageDataPacket heritage;
    private List<UUID> availableHeritageIds = List.of();
    private List<Node> nodes = List.of();
    private List<Node> lostHistoryNodes = List.of();
    private int guiLeft;
    private int guiTop;
    private double minX, maxX, maxY;
    private double centerX, centerY;
    private double zoom = 1.0;
    private @Nullable Node hoveredNode;
    private final Map<String, ResourceLocation> remoteSkins = new HashMap<>();
    private final Set<String> requestedSkins = new HashSet<>();
    private Button previousHeritageButton;
    private Button nextHeritageButton;
    private @Nullable UUID shownHeritageId;
    private Component displayTitle = DEFAULT_TITLE;
    private @Nullable HeritageName titleName;
    private boolean titleIsHeritageName;

    public HeritageScreen(@Nullable Screen backScreen, @Nullable String targetName) {
        this(backScreen, targetName, null, false);
    }

    private HeritageScreen(@Nullable Screen backScreen, @Nullable String targetName, @Nullable BlockPos lecternPos, boolean canTakeBook) {
        super(GameNarrator.NO_TITLE);
        this.backScreen = backScreen;
        this.targetName = targetName;
        this.lecternPos = lecternPos;
        this.canTakeBook = canTakeBook;
    }

    public static HeritageScreen forLectern(BlockPos lecternPos, boolean canTakeBook) {
        return new HeritageScreen(null, null, lecternPos, canTakeBook);
    }

    public boolean isShowingLectern(BlockPos pos) {
        return pos.equals(this.lecternPos);
    }

    public void allowTakingBook() {
        this.canTakeBook = true;
        if (this.takeBookButton != null) {
            this.takeBookButton.visible = true;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        this.guiLeft = (this.width - SCREEN_WIDTH) / 2;
        this.guiTop = (this.height - SCREEN_HEIGHT) / 2;

        if (this.lecternPos == null) {
            this.addRenderableWidget(Button.builder(Component.translatable("gui.back"),
                b -> this.minecraft.setScreen(this.backScreen))
                .bounds(this.guiLeft + 4, this.guiTop + 194, 80, 20).build());
        } else if (this.minecraft.player != null && this.minecraft.player.mayBuild()) {
            this.takeBookButton = this.addRenderableWidget(Button.builder(Component.translatable("lectern.take_book"),
                b -> {
                    ModNetwork.sendTakeLecternBook(this.lecternPos);
                    this.onClose();
                }).bounds(this.guiLeft + 4, this.guiTop + 194, 80, 20).build());
            this.takeBookButton.visible = this.canTakeBook;
        }

        int center = this.guiLeft + SCREEN_WIDTH / 2;
        this.previousHeritageButton = this.addRenderableWidget(Button.builder(Component.literal("<"),
            b -> this.cycleHeritage(-1)).bounds(center - HERITAGE_NUMBER_WIDTH / 2 - 20, this.guiTop + 194, 20, 20).build());
        this.nextHeritageButton = this.addRenderableWidget(Button.builder(Component.literal(">"),
            b -> this.cycleHeritage(1)).bounds(center + HERITAGE_NUMBER_WIDTH / 2, this.guiTop + 194, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"),
            b -> this.minecraft.setScreen(null)).bounds(this.guiLeft + 168, this.guiTop + 194, 80, 20).build());
        this.updateHeritageNavigation();

        if (this.heritage == null) {
            this.requestHeritage(null);
        }
    }

    public void setHeritage(ModNetwork.HeritageDataPacket packet) {
        this.heritage = packet;
        this.shownHeritageId = packet.heritageId().orElse(null);
        this.availableHeritageIds = packet.heritageIds();
        this.updateHeritageNavigation();
        this.rebuildTree();
    }

    private int getShownHeritageIndex() {
        return this.shownHeritageId == null ? -1 : this.availableHeritageIds.indexOf(this.shownHeritageId);
    }

    private void cycleHeritage(int direction) {
        int idx = this.getShownHeritageIndex();
        int next = idx + direction;
        if (idx >= 0 && next >= 0 && next < this.availableHeritageIds.size()) {
            this.requestHeritage(this.availableHeritageIds.get(next));
        }
    }

    private void requestHeritage(@Nullable UUID heritageId) {
        if (heritageId != null) this.shownHeritageId = heritageId;
        this.heritage = null;
        this.nodes = List.of();
        this.lostHistoryNodes = List.of();
        this.updateHeritageNavigation();
        ModNetwork.sendRequestHeritage(heritageId, this.targetName, this.lecternPos);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.lecternPos != null && !this.canStillReadLectern(this.lecternPos)) {
            this.onClose();
        }
    }

    private boolean canStillReadLectern(BlockPos pos) {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null) return false;
        BlockState state = this.minecraft.level.getBlockState(pos);
        return state.getBlock() instanceof LecternBlock
            && state.getValue(LecternBlock.HAS_BOOK)
            && this.minecraft.player.canInteractWithBlock(pos, 4.0);
    }

    private void updateHeritageNavigation() {
        boolean visible = this.availableHeritageIds.size() > 1;
        int idx = this.getShownHeritageIndex();
        if (this.previousHeritageButton != null) {
            this.previousHeritageButton.visible = visible;
            this.previousHeritageButton.active = idx > 0;
        }
        if (this.nextHeritageButton != null) {
            this.nextHeritageButton.visible = visible;
            this.nextHeritageButton.active = idx >= 0 && idx < this.availableHeritageIds.size() - 1;
        }
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.renderContents(graphics, mouseX, mouseY);
        graphics.blit(WINDOW_LOCATION, this.guiLeft, this.guiTop, 0, 0, SCREEN_WIDTH, SCREEN_HEIGHT, 256, 256);
        this.drawTitle(graphics, this.guiLeft + 8, this.guiTop + 6);
        int idx = this.getShownHeritageIndex();
        if (this.availableHeritageIds.size() > 1 && idx >= 0) {
            String number = toRomanNumeral(idx + 1);
            graphics.drawString(this.font, number, this.guiLeft + SCREEN_WIDTH / 2 - this.font.width(number) / 2,
                this.guiTop + 194 + (20 - this.font.lineHeight) / 2 + 1, 0xFF000000, false);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.hoveredNode != null) {
            this.renderHeritageTooltip(graphics, this.hoveredNode.displayName, mouseX, mouseY);
        }
    }

    private void renderHeritageTooltip(GuiGraphics graphics, HeritageName name, int mouseX, int mouseY) {
        int textW = HeritageNameRenderer.width(this.font, name);
        int textH = 10;
        int tx = mouseX + 12;
        int ty = mouseY - 12;
        if (tx + textW + 6 > this.width) tx = Math.max(4, mouseX - 16 - textW);
        if (ty + textH + 6 > this.height) ty = this.height - textH - 6;
        if (ty < 4) ty = 4;

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        int bg = 0xF0100010;
        int borderTop = 0x505000FF;
        int borderBot = 0x5028007F;
        graphics.fill(tx - 3, ty - 4, tx + textW + 3, ty - 3, bg);
        graphics.fill(tx - 3, ty + textH + 3, tx + textW + 3, ty + textH + 4, bg);
        graphics.fill(tx - 3, ty - 3, tx + textW + 3, ty + textH + 3, bg);
        graphics.fill(tx - 4, ty - 3, tx - 3, ty + textH + 3, bg);
        graphics.fill(tx + textW + 3, ty - 3, tx + textW + 4, ty + textH + 3, bg);
        graphics.fillGradient(tx - 3, ty - 3 + 1, tx - 3 + 1, ty + textH + 3 - 1, borderTop, borderBot);
        graphics.fillGradient(tx + textW + 2, ty - 3 + 1, tx + textW + 3, ty + textH + 3 - 1, borderTop, borderBot);
        graphics.fill(tx - 3, ty - 3, tx + textW + 3, ty - 3 + 1, borderTop);
        graphics.fill(tx - 3, ty + textH + 2, tx + textW + 3, ty + textH + 3, borderBot);
        HeritageNameRenderer.draw(graphics, this.font, name, tx, ty + 1, 0xFFFFFFFF, true, HeritageNameRenderer.Ink.TOOLTIP);
        graphics.pose().popPose();
    }

    private void drawTitle(GuiGraphics graphics, int x, int y) {
        if (this.titleName == null) {
            graphics.drawString(this.font, this.displayTitle, x, y, 0xFF000000, false);
            return;
        }
        if (this.titleIsHeritageName) {
            HeritageNameRenderer.draw(graphics, this.font, this.titleName, x, y, 0xFF000000, false, HeritageNameRenderer.Ink.PAPER);
            return;
        }
        String format = Component.translatable(TITLE_OF_KEY, TITLE_NAME_PLACEHOLDER).getString();
        int split = format.indexOf(TITLE_NAME_PLACEHOLDER);
        String prefix = split < 0 ? format : format.substring(0, split);
        String suffix = split < 0 ? "" : format.substring(split + TITLE_NAME_PLACEHOLDER.length());
        graphics.drawString(this.font, prefix, x, y, 0xFF000000, false);
        x += this.font.width(prefix);
        if (split >= 0) {
            HeritageNameRenderer.draw(graphics, this.font, this.titleName, x, y, 0xFF000000, false, HeritageNameRenderer.Ink.PAPER);
            x += HeritageNameRenderer.width(this.font, this.titleName);
        }
        graphics.drawString(this.font, suffix, x, y, 0xFF000000, false);
    }

    private void renderContents(GuiGraphics graphics, int mouseX, int mouseY) {
        int contentX = this.guiLeft + 9;
        int contentY = this.guiTop + 18;
        this.hoveredNode = this.getNodeAt(mouseX, mouseY);

        graphics.enableScissor(contentX, contentY, contentX + CONTENT_WIDTH, contentY + CONTENT_HEIGHT);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(contentX, contentY, 0.0F);
        pose.translate((float) (CONTENT_WIDTH / 2.0 + this.centerX), (float) (CONTENT_TOP_PADDING + this.centerY), 0.0F);
        pose.scale((float) this.zoom, (float) this.zoom, 1.0F);
        this.drawParchmentBackground(graphics);

        if (this.heritage == null) {
            pose.popPose();
        } else if (this.nodes.isEmpty()) {
            pose.popPose();
            Component text = this.heritage.notice().orElse(Component.translatable("gui.vampirism_additions.heritage.empty"));
            List<FormattedCharSequence> lines = this.font.split(text, CONTENT_WIDTH - 20);
            int lineY = contentY + CONTENT_HEIGHT / 2 - lines.size() * this.font.lineHeight / 2;
            for (FormattedCharSequence line : lines) {
                graphics.drawCenteredString(this.font, line, contentX + CONTENT_WIDTH / 2, lineY, 0xFFFFFFFF);
                lineY += this.font.lineHeight;
            }
        } else {
            this.drawConnections(graphics);
            this.drawLostHistorySections(graphics);
            for (Node node : this.nodes) {
                this.drawNode(graphics, node);
            }
            pose.popPose();
        }
        graphics.disableScissor();
    }

    private void drawParchmentBackground(GuiGraphics graphics) {
        int minTX = -(int) ((CONTENT_WIDTH / 2.0 + this.centerX) / 64.0 / this.zoom) - 1;
        int maxTX = (int) ((CONTENT_WIDTH / 2.0 - this.centerX) / 64.0 / this.zoom) + 1;
        int minTY = -(int) ((CONTENT_TOP_PADDING + this.centerY) / 64.0 / this.zoom) - 1;
        int maxTY = (int) ((CONTENT_HEIGHT - this.centerY) / 64.0 / this.zoom) + 1;
        for (int tx = minTX; tx <= maxTX; ++tx) {
            for (int ty = minTY; ty <= maxTY; ++ty) {
                long hash = tileHash(tx, ty);
                ResourceLocation pageTex = this.getPageTexture(hash);
                int rotation = (int) ((hash >>> 24) & 3);
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(64 * tx + 32, 64 * ty + 32, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(rotation * 90.0F));
                graphics.blit(pageTex, -32, -32, 0, 0, 64, 64, 64, 64);
                pose.popPose();
            }
        }
    }

    private static long tileHash(int x, int y) {
        long hash = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ 0x165667B19E3779F9L;
        hash = (hash ^ (hash >>> 33)) * 0xFF51AFD7ED558CCDL;
        hash = (hash ^ (hash >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return hash ^ (hash >>> 33);
    }

    private ResourceLocation getPageTexture(long hash) {
        boolean prev = this.heritage != null && !this.heritage.currentHeritage();
        List<PageTexture> list = prev ? PREVIOUS_PAGE_TEXTURES : CURRENT_PAGE_TEXTURES;
        int weight = prev ? PREVIOUS_PAGE_WEIGHT : CURRENT_PAGE_WEIGHT;
        int sel = (int) Long.remainderUnsigned(hash >>> 32, weight);
        for (PageTexture pt : list) {
            sel -= pt.weight();
            if (sel < 0) return pt.texture();
        }
        return list.getFirst().texture();
    }

    private void drawLostHistorySections(GuiGraphics graphics) {
        int firstTX = -(int) ((CONTENT_WIDTH / 2.0 + this.centerX) / 32.0 / this.zoom) - 1;
        int lastTX = (int) ((CONTENT_WIDTH / 2.0 - this.centerX) / 32.0 / this.zoom) + 1;
        for (Node node : this.lostHistoryNodes) {
            int y = node.y;
            for (int tx = firstTX; tx <= lastTX; ++tx) {
                graphics.blit(LOST_HISTORY_TEXTURE, 32 * tx, y, 0, 0, 32, LOST_HISTORY_HEIGHT, 32, 32);
            }
        }
    }

    private void drawConnections(GuiGraphics graphics) {
        int lineColor = 0xFF9D314A;
        for (Node node : this.nodes) {
            if (node.parent == null) continue;
            Node parent = node.parent;
            int parentBottom = parent.y + (parent.lostHistoryNode ? LOST_HISTORY_HEIGHT : NODE_SIZE) - 1;
            if (node.lostHistoryNode) {
                graphics.vLine(parent.x, parentBottom, node.y, lineColor);
                continue;
            }
            int branchY = parent.lostHistoryNode
                ? parent.y + LOST_HISTORY_HEIGHT + getConnectionLength()
                : parent.y + NODE_SIZE + (node.y - parent.y - NODE_SIZE) / 2;
            graphics.vLine(parent.x, parentBottom, branchY, lineColor);
            graphics.hLine(Math.min(parent.x, node.x), Math.max(parent.x, node.x), branchY, lineColor);
            graphics.vLine(node.x, branchY, node.y, lineColor);
        }
    }

    private void drawNode(GuiGraphics graphics, Node node) {
        if (node.lostHistoryNode) return;
        int left = node.x - NODE_SIZE / 2;
        ResourceLocation skinTexture = this.getSkinTexture(node);

        graphics.blit(node.frame, left, node.y, 0, 0, NODE_SIZE, NODE_SIZE, NODE_SIZE, NODE_SIZE);
        if (skinTexture != null) {
            this.drawFace(graphics, skinTexture, left + 5, node.y + 5);
        } else if (node.face != null) {
            graphics.blit(node.face, left + 5, node.y + 5, 0, 0, 16, 16, 16, 16);
        } else {
            graphics.drawString(this.font, "?", node.x - this.font.width("?") / 2, node.y + 9, 0xFF000000, false);
        }
    }

    private void drawFace(GuiGraphics graphics, ResourceLocation skinTexture, int x, int y) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(2.0F, 2.0F, 1.0F);
        graphics.blit(skinTexture, 0, 0, 8, 8, 8, 8, 64, 64);
        graphics.blit(skinTexture, 0, 0, 40, 8, 8, 8, 64, 64);
        pose.popPose();
    }

    private @Nullable ResourceLocation getSkinTexture(Node node) {
        if (node.playerId != null) {
            if (this.minecraft != null && this.minecraft.getConnection() != null) {
                PlayerInfo info = this.minecraft.getConnection().getPlayerInfo(node.playerId);
                if (info != null) {
                    return info.getSkin().texture();
                }
            }
            String key = "p:" + node.playerId;
            ResourceLocation cached = this.remoteSkins.get(key);
            if (cached != null) return cached;
            this.requestRemoteSkin(key, node.name);
            return null;
        }
        if (node.staticId != null && node.face == null) {
            String skinProfile = com.never_albert.vampirismadditions.heritage.PredefinedHeritages.getSupporterSkinProfile(node.staticId);
            if (skinProfile != null) {
                String key = "s:" + node.staticId;
                ResourceLocation cached = this.remoteSkins.get(key);
                if (cached != null) return cached;
                this.requestRemoteSkin(key, skinProfile);
            }
        }
        return null;
    }

    private void requestRemoteSkin(String key, String profileName) {
        if (profileName == null || profileName.isBlank() || !this.requestedSkins.add(key)) return;
        SkullBlockEntity.fetchGameProfile(profileName).thenAccept(optProfile -> {
            if (optProfile.isPresent() && this.minecraft != null) {
                this.minecraft.execute(() -> {
                    this.minecraft.getSkinManager().getOrLoad(optProfile.get()).thenAccept(skin ->
                        this.minecraft.execute(() -> this.remoteSkins.put(key, skin.texture()))
                    );
                });
            }
        });
    }

    private @Nullable Node getNodeAt(double mouseX, double mouseY) {
        if (!this.isMouseOverContent(mouseX, mouseY) || this.nodes.isEmpty()) return null;
        double sx = (mouseX - (this.guiLeft + 9 + CONTENT_WIDTH / 2.0) - this.centerX) / this.zoom;
        double sy = (mouseY - (this.guiTop + 18 + CONTENT_TOP_PADDING) - this.centerY) / this.zoom;
        for (Node node : this.nodes) {
            if (node.lostHistoryNode) continue;
            if (sx >= node.x - NODE_SIZE / 2.0 && sx < node.x + NODE_SIZE / 2.0 && sy >= node.y && sy < node.y + NODE_SIZE) {
                return node;
            }
        }
        return null;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.isMouseOverContent(mouseX, mouseY)) {
            this.center(this.centerX + dragX, this.centerY + dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!this.isMouseOverContent(mouseX, mouseY) || this.nodes.isEmpty()) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        double sx = (mouseX - (this.guiLeft + 9 + CONTENT_WIDTH / 2.0) - this.centerX) / this.zoom;
        double sy = (mouseY - (this.guiTop + 18 + CONTENT_TOP_PADDING) - this.centerY) / this.zoom;
        this.zoom = Mth.clamp(this.zoom + (scrollX + scrollY) * 0.1, MIN_ZOOM, MAX_ZOOM);
        this.center(
            mouseX - (this.guiLeft + 9 + CONTENT_WIDTH / 2.0) - sx * this.zoom,
            mouseY - (this.guiTop + 18 + CONTENT_TOP_PADDING) - sy * this.zoom
        );
        return true;
    }

    private boolean isMouseOverContent(double mouseX, double mouseY) {
        return mouseX >= this.guiLeft + 9 && mouseX < this.guiLeft + 9 + CONTENT_WIDTH
            && mouseY >= this.guiTop + 18 && mouseY < this.guiTop + 18 + CONTENT_HEIGHT;
    }

    private void rebuildTree() {
        if (this.heritage == null) return;
        Map<String, Node> staticById = new HashMap<>();
        this.heritage.staticMembers().stream()
            .sorted(Comparator.comparing((ModNetwork.HeritageStaticMember m) -> m.name().plain(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ModNetwork.HeritageStaticMember::id))
            .forEach(m -> staticById.put(m.id(), m.name().isEmpty() && m.lostHistory()
                ? new Node(null, m.id(), HeritageName.EMPTY, null, m.parentId().orElse(null), false, null, true)
                : new Node(null, m.id(), m.name(), null, m.parentId().orElse(null), m.lostHistory(), faceTex(m.face().orElse(null)), false)));

        Map<UUID, Node> playersById = new HashMap<>();
        this.heritage.members().stream()
            .sorted(Comparator.comparing(ModNetwork.HeritagePlayerMember::playerName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ModNetwork.HeritagePlayerMember::playerId))
            .forEach(m -> playersById.put(m.playerId(), new Node(m.playerId(), null, m.playerName(), m.parentPlayerId().orElse(null), m.parentNpcId().orElse(null), false)));

        List<Node> roots = new ArrayList<>();
        for (Node n : staticById.values()) {
            n.parent = n.parentStaticId != null ? staticById.get(n.parentStaticId) : null;
            if (n.parent == null) roots.add(n);
            else n.parent.children.add(n);
        }
        for (Node n : playersById.values()) {
            n.parent = n.parentPlayerId != null ? playersById.get(n.parentPlayerId) : null;
            if (n.parent == null && n.parentStaticId != null) {
                n.parent = staticById.get(n.parentStaticId);
            }
            if (n.parent == null) roots.add(n);
            else n.parent.children.add(n);
        }
        roots.sort(Node.ORDER);
        staticById.values().forEach(n -> n.children.sort(Node.ORDER));
        playersById.values().forEach(n -> n.children.sort(Node.ORDER));

        List<Node> allNodes = new ArrayList<>(staticById.values());
        allNodes.addAll(playersById.values());
        if (this.heritage.founderName().isPresent() && !roots.isEmpty()) {
            Node founder = new Node(null, null, this.heritage.founderName().get(), null, null, false);
            for (Node root : roots) {
                root.parent = founder;
                founder.children.add(root);
            }
            allNodes.add(founder);
            roots = List.of(founder);
        }

        Node titleNode = roots.size() == 1 ? roots.getFirst() : null;
        if (titleNode != null && titleNode.lostHistoryNode) {
            titleNode = titleNode.children.size() == 1 ? titleNode.children.getFirst() : null;
        }
        this.titleIsHeritageName = this.heritage.heritageName().isPresent();
        this.titleName = this.titleIsHeritageName
            ? this.heritage.heritageName().get()
            : (titleNode != null ? titleNode.displayName : null);
        if (this.titleName == null) {
            this.displayTitle = DEFAULT_TITLE;
        } else {
            this.displayTitle = this.titleIsHeritageName
                ? Component.literal(this.titleName.plain())
                : Component.translatable(TITLE_OF_KEY, this.titleName.plain());
        }

        List<Node> lostList = new ArrayList<>();
        for (Node root : roots) this.insertLostHistoryNodes(root, lostList);
        allNodes.addAll(lostList);
        staticById.values().stream().filter(n -> n.lostHistoryNode).forEach(lostList::add);
        this.lostHistoryNodes = List.copyOf(lostList);

        int cursor = 0;
        for (Node root : roots) cursor = this.layout(root, cursor);
        this.nodes = List.copyOf(allNodes);
        if (this.nodes.isEmpty()) {
            this.centerX = 0;
            this.centerY = 0;
            return;
        }
        double treeCenter = (this.nodes.stream().mapToInt(n -> n.x - NODE_SIZE / 2).min().orElse(0)
            + this.nodes.stream().mapToInt(n -> n.x + NODE_SIZE / 2).max().orElse(0)) / 2.0;
        for (Node n : this.nodes) n.x -= (int) treeCenter;
        this.minX = this.nodes.stream().mapToInt(n -> n.x - NODE_SIZE / 2).min().orElse(0);
        this.maxX = this.nodes.stream().mapToInt(n -> n.x + NODE_SIZE / 2).max().orElse(0);
        this.maxY = this.nodes.stream().mapToInt(n -> n.y + NODE_SIZE).max().orElse(0);
        this.center(0, 0);
    }

    private void insertLostHistoryNodes(Node node, List<Node> list) {
        if (node.lostHistory) {
            Node lost = Node.lostHistory();
            lost.parent = node;
            lost.children.addAll(node.children);
            for (Node c : lost.children) c.parent = lost;
            node.children.clear();
            node.children.add(lost);
            list.add(lost);
        }
        for (Node c : node.children) this.insertLostHistoryNodes(c, list);
    }

    private int layout(Node node, int cursor) {
        if (node.parent == null) {
            node.y = 0;
        } else if (node.lostHistoryNode) {
            node.y = node.parent.y + NODE_SIZE + getConnectionLength();
        } else if (node.parent.lostHistoryNode) {
            node.y = node.parent.y + LOST_HISTORY_HEIGHT + 2 * getConnectionLength();
        } else {
            node.y = node.parent.y + ROW_HEIGHT;
        }
        if (node.children.isEmpty()) {
            node.x = cursor + NODE_SIZE / 2;
            return cursor + NODE_SIZE + NODE_GAP;
        }
        int firstLeft = cursor;
        for (Node c : node.children) cursor = this.layout(c, cursor);
        node.x = (firstLeft + cursor - NODE_GAP) / 2;
        return cursor;
    }

    private static int getConnectionLength() {
        return (ROW_HEIGHT - NODE_SIZE) / 2;
    }

    private void center(double x, double y) {
        if (this.nodes.isEmpty()) {
            this.centerX = 0;
            this.centerY = 0;
            return;
        }
        double minCX = CONTENT_WIDTH / 2.0 - this.maxX * this.zoom;
        double maxCX = -CONTENT_WIDTH / 2.0 - this.minX * this.zoom;
        this.centerX = minCX > maxCX ? 0 : Mth.clamp(x, minCX, maxCX);
        double minCY = CONTENT_HEIGHT - CONTENT_TOP_PADDING - this.maxY * this.zoom;
        this.centerY = minCY > 0 ? 0 : Mth.clamp(y, minCY, 0);
    }

    private static @Nullable ResourceLocation faceTex(@Nullable String face) {
        return face == null ? null : tex("textures/gui/sprites/heritage/face/" + face + ".png");
    }

    private static String toRomanNumeral(int number) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROMAN_VALUES.length; i++) {
            while (number >= ROMAN_VALUES[i]) {
                sb.append(ROMAN_SYMBOLS[i]);
                number -= ROMAN_VALUES[i];
            }
        }
        return sb.toString();
    }

    private record PageTexture(ResourceLocation texture, int weight) {}

    private static final class Node {
        private static final Comparator<Node> ORDER = Comparator.comparing((Node n) -> n.name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Node::key);

        private final @Nullable UUID playerId;
        private final @Nullable String staticId;
        private final HeritageName displayName;
        private final String name;
        private final @Nullable UUID parentPlayerId;
        private final @Nullable String parentStaticId;
        private final boolean lostHistory;
        private final @Nullable ResourceLocation face;
        private final boolean lostHistoryNode;
        private final List<Node> children = new ArrayList<>();
        private final ResourceLocation frame = HERITAGE_FRAMES.get(RANDOM.nextInt(HERITAGE_FRAMES.size()));
        private @Nullable Node parent;
        private int x, y;

        private Node(@Nullable UUID playerId, @Nullable String staticId, String name, @Nullable UUID parentPlayerId, @Nullable String parentStaticId, boolean lostHistory) {
            this(playerId, staticId, HeritageName.literal(name), parentPlayerId, parentStaticId, lostHistory, null, false);
        }

        private Node(@Nullable UUID playerId, @Nullable String staticId, HeritageName displayName, @Nullable UUID parentPlayerId, @Nullable String parentStaticId, boolean lostHistory, @Nullable ResourceLocation face, boolean lostHistoryNode) {
            this.playerId = playerId;
            this.staticId = staticId;
            this.displayName = displayName;
            this.name = displayName.plain();
            this.parentPlayerId = parentPlayerId;
            this.parentStaticId = parentStaticId;
            this.lostHistory = lostHistory;
            this.face = face;
            this.lostHistoryNode = lostHistoryNode;
        }

        private static Node lostHistory() {
            return new Node(null, null, HeritageName.EMPTY, null, null, false, null, true);
        }

        private String key() {
            if (this.playerId != null) return "player:" + this.playerId;
            if (this.staticId != null) return "static:" + this.staticId;
            return "founder:" + this.name;
        }
    }
}
