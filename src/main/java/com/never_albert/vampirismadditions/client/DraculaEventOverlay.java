package com.never_albert.vampirismadditions.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEvent;
import com.never_albert.vampirismadditions.entity.dracula.FightStage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Exact backport of Vampirism 26.x crimson Dracula boss bar overlay (Forge 1.20.1).
 */
public final class DraculaEventOverlay {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/overlay/dracula_event_crimson.png");

    private static final int TEX_W = 512;
    private static final int TEX_H = 128;
    private static final float SCALE = 0.7F;

    private static final int FRAME_W = 318;
    private static final int FRAME_H = 40;
    private static final int BAR_X = 12;
    private static final int BAR_Y = 15;
    private static final int BAR_W = 294;
    private static final int BAR_H = 10;
    private static final int[] GEM_X = {142, 156, 170};
    private static final int GEM_Y = 30;

    private static final int V_FILL = 40;
    private static final int V_FILL_INVULNERABLE = 70;
    private static final int V_TRAIL = 80;
    private static final int V_SHIELD = 90;
    private static final int V_GLOW = 100;
    private static final int U_GEM = 368;
    private static final int U_EDGE = 376;

    private static final long FADE_MS = 250;
    private static final long FLASH_MS = 350;
    private static final long TRAIL_HOLD_MS = 500;
    private static final float TRAIL_SPEED_PER_MS = 0.0006F;

    @Nullable
    private static DraculaEvent event;
    private static float trailPercentage;
    private static long lastTrailUpdate;
    private static long lastDamageTime;
    private static long invulnerableChangeTime;
    private static long flashTime;

    private DraculaEventOverlay() {}

    public static void handlePacket(int op, UUID id, float percentage, FightStage stage, boolean invulnerable) {
        if (op == 0) {
            event = new DraculaEvent(id, percentage, stage, invulnerable);
            trailPercentage = percentage;
            invulnerableChangeTime = 0;
            flashTime = 0;
            lastTrailUpdate = Util.getMillis();
        } else if (op == 2) {
            if (event != null && event.id().equals(id)) {
                event = null;
            }
        } else if (op == 1 && event != null && event.id().equals(id)) {
            long now = Util.getMillis();
            if (percentage < event.getPercentage()) {
                lastDamageTime = now;
            }
            event.setPercentage(percentage);
            if (stage != event.getStage()) {
                flashTime = now;
                event.setStage(stage);
            }
            if (invulnerable != event.isInvulnerable()) {
                invulnerableChangeTime = now;
                flashTime = now;
                event.setInvulnerable(invulnerable);
            }
        }
    }

    public static void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        if (event == null || Minecraft.getInstance().options.hideGui) return;
        long now = Util.getMillis();
        updateTrail(now);

        float percentage = Mth.clamp(event.getPercentage(), 0.0F, 1.0F);
        float pulse = 0.5F + 0.5F * Mth.sin(now / 220.0F);
        float invulnerableFade = Mth.clamp((now - invulnerableChangeTime) / (float) FADE_MS, 0.0F, 1.0F);
        if (!event.isInvulnerable()) {
            invulnerableFade = 1.0F - invulnerableFade;
        }

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.scale(SCALE, SCALE, 1.0F);
        int x = (int) (screenWidth / SCALE / 2.0F - FRAME_W / 2.0F);
        int y = 3;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        guiGraphics.blit(TEXTURE, x, y, 0, 0, FRAME_W, FRAME_H, TEX_W, TEX_H);

        int fillWidth = Math.round(BAR_W * percentage);
        int trailWidth = Math.round(BAR_W * trailPercentage);
        if (trailWidth > fillWidth) {
            guiGraphics.blit(TEXTURE, x + BAR_X + fillWidth, y + BAR_Y, fillWidth, V_TRAIL, trailWidth - fillWidth, BAR_H, TEX_W, TEX_H);
        }
        if (fillWidth > 0) {
            int stageRow = Mth.clamp(event.getStage().ordinal() - 1, 0, 2);
            guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 0, V_FILL + stageRow * BAR_H, fillWidth, BAR_H, TEX_W, TEX_H);
            if (invulnerableFade > 0.0F) {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, invulnerableFade);
                guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 0, V_FILL_INVULNERABLE, fillWidth, BAR_H, TEX_W, TEX_H);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
            if (fillWidth >= 2) {
                guiGraphics.blit(TEXTURE, x + BAR_X + fillWidth - 2, y + BAR_Y, U_EDGE, V_FILL, 2, BAR_H, TEX_W, TEX_H);
            }
        }

        if (invulnerableFade > 0.0F) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, invulnerableFade * (0.7F + 0.3F * pulse));
            guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 0, V_SHIELD, BAR_W, BAR_H, TEX_W, TEX_H);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, invulnerableFade * (0.3F + 0.7F * pulse));
            guiGraphics.blit(TEXTURE, x + BAR_X - 3, y + BAR_Y - 3, 0, V_GLOW, BAR_W + 6, BAR_H + 6, TEX_W, TEX_H);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        float flash = 1.0F - Mth.clamp((now - flashTime) / (float) FLASH_MS, 0.0F, 1.0F);
        if (flash > 0.0F) {
            int color = FastColor.ARGB32.color((int) (flash * 0.6F * 255), 255, 255, 255);
            guiGraphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, color);
        }

        int stage = event.getStage().ordinal();
        for (int i = 0; i < Math.min(stage, GEM_X.length); i++) {
            float alpha = i == stage - 1 ? 0.55F + 0.45F * pulse : 1.0F;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
            guiGraphics.blit(TEXTURE, x + GEM_X[i], y + GEM_Y, U_GEM, V_FILL, 7, 7, TEX_W, TEX_H);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void updateTrail(long now) {
        float percentage = event.getPercentage();
        if (trailPercentage <= percentage) {
            trailPercentage = percentage;
        } else if (now - lastDamageTime > TRAIL_HOLD_MS) {
            trailPercentage = Math.max(percentage, trailPercentage - (now - lastTrailUpdate) * TRAIL_SPEED_PER_MS);
        }
        lastTrailUpdate = now;
    }
}
