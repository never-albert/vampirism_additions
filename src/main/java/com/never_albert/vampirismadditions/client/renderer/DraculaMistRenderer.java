package com.never_albert.vampirismadditions.client.renderer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import com.never_albert.vampirismadditions.entity.dracula.DraculaState;
import com.never_albert.vampirismadditions.registry.ModActions;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Exact backport of Vampirism 26.1.2 volumetric raymarched MistRenderer + MistStateTracker (Forge 1.20.1).
 */
public final class DraculaMistRenderer {
    private static final float WIDTH_SCALE = 6.0F;
    private static final float HEIGHT_SCALE = 1.0F;
    private static final float CENTER_HEIGHT_SCALE = 0.5F;
    private static final float TRAIL_STRETCH = 0.4F;
    private static final float TRAIL_SPEED_CAP = 0.6F;
    private static final float SUPPORT_SCALE = 1.15F * 1.15F;

    private static final float FADE_TICKS = 6.0F;
    private static final float VELOCITY_SMOOTHING = 0.12F;
    private static final float FLOW_STRENGTH = 0.6F;

    private static final int NOISE_SIZE = 256;
    private static final int SLICE_STEP_X = 37;
    private static final int SLICE_STEP_Y = 17;
    private static final long NOISE_SEED = 0x5F3759DFL;

    @Nullable
    private static ShaderInstance mistShader;
    @Nullable
    private static DynamicTexture noiseTexture;

    private static final Map<UUID, MistState> STATES = new HashMap<>();
    private static final List<MistInstance> INSTANCES = new ArrayList<>();

    private DraculaMistRenderer() {}

    public static void setMistShader(@Nullable ShaderInstance shader) {
        mistShader = shader;
    }

    public static void clearState() {
        STATES.clear();
        INSTANCES.clear();
    }

    public static boolean isPlayerMisting(Player player) {
        return VampirePlayer.getOpt(player)
            .map(vp -> vp.getActionHandler().isActionActive(ModActions.MIST.getId()))
            .orElse(false);
    }

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            STATES.clear();
            return;
        }
        if (mc.isPaused()) return;

        for (Entity entity : mc.level.entitiesForRendering()) {
            boolean misting = (entity instanceof DraculaEntity d && d.getState() == DraculaState.MIST)
                || (entity instanceof Player p && isPlayerMisting(p));
            MistState state = STATES.get(entity.getUUID());
            if (state == null) {
                if (!misting) continue;
                state = new MistState(entity.position());
                STATES.put(entity.getUUID(), state);
            }
            state.tick(entity.position(), misting);
        }
        STATES.values().removeIf(s -> s.fadeCurrent <= 0.0F);
    }

    public static void submitMistCloud(LivingEntity entity, float partialTick, PoseStack poseStack) {
        MistState state = STATES.get(entity.getUUID());
        float fade = state != null ? Mth.lerp(partialTick, state.fadePrevious, state.fadeCurrent) : 1.0F;
        if (fade <= 0.0F) return;

        float entityWidth = entity.getBbWidth();
        float entityHeight = entity.getBbHeight();
        if (entityWidth <= 0.0F || entityHeight <= 0.0F) return;

        float radiusXZ = entityWidth * WIDTH_SCALE * 0.5F;
        float radiusY = entityHeight * HEIGHT_SCALE * 0.5F;

        Vector4f transformed = poseStack.last().pose().transform(new Vector4f(0.0F, entityHeight * CENTER_HEIGHT_SCALE, 0.0F, 1.0F));
        Vec3 center = new Vec3(transformed.x, transformed.y, transformed.z);
        if (center.lengthSqr() < 1.0E-8) return;

        Vec3 velocity = state != null ? state.velocity : Vec3.ZERO;
        Vec3 flow = state != null ? state.flow : Vec3.ZERO;

        float speed = (float) Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        float headingX = speed > 1.0E-4F ? (float) (velocity.x / speed) : 0.0F;
        float headingZ = speed > 1.0E-4F ? (float) (velocity.z / speed) : 0.0F;
        float trailStretch = TRAIL_STRETCH * Math.min(speed / TRAIL_SPEED_CAP, 1.0F);

        float supportXZ = radiusXZ * SUPPORT_SCALE * (1.0F + trailStretch);
        float supportY = radiusY * SUPPORT_SCALE * (1.0F + trailStretch);

        INSTANCES.add(new MistInstance(center, flow, radiusXZ, radiusY, supportXZ, supportY, headingX, headingZ, speed, fade, trailStretch));
    }

    public static void renderSubmitted(Matrix4f modelView, Matrix4f projection) {
        if (INSTANCES.isEmpty()) return;
        ShaderInstance shader = mistShader;
        if (shader == null) {
            INSTANCES.clear();
            return;
        }
        try {
            int noiseTexId = getOrCreateNoiseTextureId();
            int depthTexId = Minecraft.getInstance().getMainRenderTarget().getDepthTextureId();
            if (depthTexId <= 0) return;

            INSTANCES.sort(Comparator.comparingDouble((MistInstance m) -> m.center.lengthSqr()).reversed());

            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA
            );
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();

            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, noiseTexId);
            RenderSystem.setShaderTexture(1, depthTexId);

            PoseStack mvStack = RenderSystem.getModelViewStack();
            mvStack.pushPose();
            mvStack.last().pose().set(modelView);
            RenderSystem.applyModelViewMatrix();
            Matrix4f savedProj = new Matrix4f(RenderSystem.getProjectionMatrix());
            Matrix4f savedTexMat = new Matrix4f(RenderSystem.getTextureMatrix());
            RenderSystem.setProjectionMatrix(new Matrix4f(projection), RenderSystem.getVertexSorting());

            for (MistInstance inst : INSTANCES) {
                RenderSystem.setTextureMatrix(inst.pack());
                BufferBuilder buf = Tesselator.getInstance().getBuilder();
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
                buf.vertex(-1.0F, -1.0F, 0.0F).endVertex();
                buf.vertex(1.0F, -1.0F, 0.0F).endVertex();
                buf.vertex(1.0F, 1.0F, 0.0F).endVertex();
                buf.vertex(-1.0F, 1.0F, 0.0F).endVertex();
                BufferUploader.drawWithShader(buf.end());
            }

            RenderSystem.setTextureMatrix(savedTexMat);
            mvStack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(savedProj, RenderSystem.getVertexSorting());

            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        } finally {
            INSTANCES.clear();
        }
    }

    private static int getOrCreateNoiseTextureId() {
        if (noiseTexture == null) {
            byte[] first = new byte[NOISE_SIZE * NOISE_SIZE];
            byte[] second = new byte[NOISE_SIZE * NOISE_SIZE];
            Random random = new Random(NOISE_SEED);
            random.nextBytes(first);
            random.nextBytes(second);

            NativeImage image = new NativeImage(NativeImage.Format.RGBA, NOISE_SIZE, NOISE_SIZE, false);
            for (int y = 0; y < NOISE_SIZE; y++) {
                for (int x = 0; x < NOISE_SIZE; x++) {
                    int here = noiseIndex(x, y);
                    int nextSlice = noiseIndex(x + SLICE_STEP_X, y + SLICE_STEP_Y);
                    int red = first[nextSlice] & 0xFF;
                    int green = first[here] & 0xFF;
                    int blue = second[nextSlice] & 0xFF;
                    int alpha = second[here] & 0xFF;
                    image.setPixelRGBA(x, y, (alpha << 24) | (blue << 16) | (green << 8) | red);
                }
            }
            noiseTexture = new DynamicTexture(image);
            noiseTexture.setFilter(true, false);
            noiseTexture.bind();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            noiseTexture.upload();
        }
        return noiseTexture.getId();
    }

    private static int noiseIndex(int x, int y) {
        return (y & (NOISE_SIZE - 1)) * NOISE_SIZE + (x & (NOISE_SIZE - 1));
    }

    private static final class MistState {
        float fadePrevious;
        float fadeCurrent;
        Vec3 lastPosition;
        Vec3 velocity = Vec3.ZERO;
        Vec3 flow = Vec3.ZERO;

        MistState(Vec3 position) {
            this.lastPosition = position;
        }

        void tick(Vec3 position, boolean misting) {
            this.fadePrevious = this.fadeCurrent;
            this.fadeCurrent = Mth.clamp(this.fadeCurrent + (misting ? 1.0F : -1.0F) / FADE_TICKS, 0.0F, 1.0F);
            Vec3 delta = position.subtract(this.lastPosition);
            this.lastPosition = position;
            if (delta.lengthSqr() > 4.0) {
                delta = Vec3.ZERO;
            }
            this.velocity = this.velocity.scale(1.0 - VELOCITY_SMOOTHING).add(delta.scale(VELOCITY_SMOOTHING));
            this.flow = this.flow.add(this.velocity.scale(FLOW_STRENGTH));
        }
    }

    private record MistInstance(Vec3 center, Vec3 flow, float radiusXZ, float radiusY, float supportXZ,
                                float supportY, float headingX, float headingZ, float speed, float fade,
                                float trailStretch) {
        Matrix4f pack() {
            return new Matrix4f(
                (float) this.center.x, (float) this.center.y, (float) this.center.z, this.supportXZ,
                (float) this.flow.x, (float) this.flow.y, (float) this.flow.z, this.supportY,
                this.headingX, this.headingZ, this.speed, this.radiusXZ,
                this.fade, this.trailStretch, this.radiusY, 1.0F
            );
        }
    }
}
