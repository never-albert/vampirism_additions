package com.never_albert.vampirismadditions.client.overlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * 1:1 backport of Vampirism 2.0 SunBlindOverlay for Sun Sensitivity (Sanguinare Stage III+) (Forge 1.20.1).
 */
public final class SunBlindOverlay {
    private static final ResourceLocation SUN_BLIND_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/misc/sun_blind.png");

    private static float effectIntensity = 0.0F;

    private SunBlindOverlay() {}

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        float target = 0.0F;
        if (player != null && level != null && player.isAlive()
            && !Helper.isVampire(player)
            && player.hasEffect(ModEffects.SUN_SENSITIVITY.get())
            && level.dimension() == Level.OVERWORLD
            && level.isDay()
            && !level.isRaining()
            && level.canSeeSky(player.blockPosition().above())) {
            float skyAngle = level.getTimeOfDay(1.0F) * ((float) Math.PI * 2.0F);
            float sunHeight = Mth.cos(skyAngle);
            if (sunHeight > 0.05F) {
                target = Mth.clamp(sunHeight * 0.65F, 0.15F, 0.55F);
            }
        }
        float rate = target > effectIntensity ? 0.04F : 0.06F;
        effectIntensity = Mth.lerp(rate, effectIntensity, target);
        if (effectIntensity < 0.002F) effectIntensity = 0.0F;
    }

    public static void clear() {
        effectIntensity = 0.0F;
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isAlive() || !mc.options.getCameraType().isFirstPerson()) return;
        if (effectIntensity <= 0.002F) return;

        float intensity = effectIntensity;
        int veilAlpha = Mth.clamp((int) (255 * 0.18F * intensity), 0, 255);
        int washAlpha = Mth.clamp((int) (255 * 0.72F * intensity), 0, 255);
        graphics.fill(0, 0, screenWidth, screenHeight, (veilAlpha << 24) | 0x9AA0A6);
        graphics.fill(0, 0, screenWidth, screenHeight, (washAlpha << 24) | 0xFFF6E0);

        Vec3 sunOnScreen = projectSunOntoScreen(mc, screenWidth, screenHeight);
        if (sunOnScreen == null) return;

        RenderSystem.enableBlend();
        drawGlow(graphics, (float) sunOnScreen.x, (float) sunOnScreen.y, screenHeight, 1.0F, 0.95F, 0.82F, intensity);
        drawGlow(graphics, (float) sunOnScreen.x, (float) sunOnScreen.y, screenHeight * 0.7F, 1.0F, 1.0F, 1.0F, intensity);

        float cx = screenWidth / 2.0F;
        float cy = screenHeight / 2.0F;
        for (int i = 0; i < 6; i++) {
            float pos = 0.55F - i * 0.34F;
            float gx = cx + ((float) sunOnScreen.x - cx) * pos;
            float gy = cy + ((float) sunOnScreen.y - cy) * pos;
            float gSize = screenHeight * (0.075F + 0.06F * (i % 3));
            if (i % 2 == 0) {
                drawGlow(graphics, gx, gy, gSize, 1.0F, 0.90F, 0.69F, intensity * 0.5F);
            } else {
                drawGlow(graphics, gx, gy, gSize, 0.75F, 0.88F, 1.0F, intensity * 0.5F);
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void drawGlow(GuiGraphics graphics, float cx, float cy, float diameter, float r, float g, float b, float alpha) {
        if (alpha <= 0.002F) return;
        int size = (int) diameter;
        int left = (int) (cx - diameter / 2.0F);
        int top = (int) (cy - diameter / 2.0F);
        RenderSystem.setShaderColor(r, g, b, Math.min(1.0F, alpha));
        graphics.blit(SUN_BLIND_TEXTURE, left, top, 0, 0, size, size, size, size);
    }

    private static @Nullable Vec3 projectSunOntoScreen(Minecraft mc, int w, int h) {
        ClientLevel level = mc.level;
        if (level == null) return null;
        double sunAngle = level.getTimeOfDay(1.0F) * Math.PI * 2.0D;
        Vec3 sunDir = new Vec3(-Math.sin(sunAngle), Math.cos(sunAngle), 0.0D);

        Camera camera = mc.gameRenderer.getMainCamera();
        Vector3f look = camera.getLookVector();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();

        double forward = sunDir.x * look.x + sunDir.y * look.y + sunDir.z * look.z;
        if (forward <= 0.001D) return null;

        double right = -(sunDir.x * left.x + sunDir.y * left.y + sunDir.z * left.z);
        double upDot = sunDir.x * up.x + sunDir.y * up.y + sunDir.z * up.z;

        double halfVFov = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0D);
        double halfHFov = halfVFov * (w / (double) h);

        double sx = w * (0.5D + 0.5D * (right / forward) / halfHFov);
        double sy = h * (0.5D - 0.5D * (upDot / forward) / halfVFov);
        return new Vec3(sx, sy, 0.0D);
    }
}
