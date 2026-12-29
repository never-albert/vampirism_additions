package com.never_albert.vampirismadditions.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.never_albert.vampirismadditions.castle.CastleBarrierManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.List;

/**
 * Twilight-Forest-inspired shimmering crimson arcane barrier wall rendered around Vampire Castles
 * for players who have not yet reached the required Lord Level (NeoForge 1.21.1).
 */
public final class CastleBarrierRenderer {
    private static final double RENDER_DISTANCE = 34.0D;
    private static final double PATCH_RADIUS = 15.0D;
    private static final double CELL_SIZE = 2.0D;
    private static final double PARTICLE_DISTANCE = 18.0D;

    private static final DustParticleOptions AMBIENT_CRIMSON =
        new DustParticleOptions(new Vector3f(0.90F, 0.10F, 0.24F), 1.1F);

    private static volatile List<AABB> clientBarriers = Collections.emptyList();

    private CastleBarrierRenderer() {}

    public static void setBarriers(List<AABB> barriers) {
        clientBarriers = barriers == null ? Collections.emptyList() : List.copyOf(barriers);
    }

    public static void clear() {
        clientBarriers = Collections.emptyList();
    }

    public static void tickClient() {
        List<AABB> barriers = clientBarriers;
        if (barriers.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;
        if (CastleBarrierManager.canBypass(player)) return;
        if ((player.tickCount % 3) != 0) return;

        Vec3 p = player.position();
        for (AABB box : barriers) {
            double distSq = CastleBarrierManager.distanceToBoxSqr(box, p.x, p.y, p.z);
            if (distSq > PARTICLE_DISTANCE * PARTICLE_DISTANCE) continue;

            double cx = Mth.clamp(p.x, box.minX, box.maxX);
            double cy = Mth.clamp(p.y + 1.2D, box.minY, box.maxY);
            double cz = Mth.clamp(p.z, box.minZ, box.maxZ);

            // Snap closest point onto the nearest face of the box
            double dMinX = Math.abs(cx - box.minX);
            double dMaxX = Math.abs(box.maxX - cx);
            double dMinZ = Math.abs(cz - box.minZ);
            double dMaxZ = Math.abs(box.maxZ - cz);
            double dMaxY = Math.abs(box.maxY - cy);
            double minD = Math.min(Math.min(Math.min(dMinX, dMaxX), Math.min(dMinZ, dMaxZ)), dMaxY);

            double rx = (mc.level.random.nextDouble() - 0.5D) * 10.0D;
            double ry = (mc.level.random.nextDouble() - 0.5D) * 6.0D;
            double rz = (mc.level.random.nextDouble() - 0.5D) * 10.0D;

            double px = cx;
            double py = cy;
            double pz = cz;
            if (minD == dMinX) {
                px = box.minX;
                py = Mth.clamp(cy + ry, box.minY, box.maxY);
                pz = Mth.clamp(cz + rz, box.minZ, box.maxZ);
            } else if (minD == dMaxX) {
                px = box.maxX;
                py = Mth.clamp(cy + ry, box.minY, box.maxY);
                pz = Mth.clamp(cz + rz, box.minZ, box.maxZ);
            } else if (minD == dMinZ) {
                pz = box.minZ;
                px = Mth.clamp(cx + rx, box.minX, box.maxX);
                py = Mth.clamp(cy + ry, box.minY, box.maxY);
            } else if (minD == dMaxZ) {
                pz = box.maxZ;
                px = Mth.clamp(cx + rx, box.minX, box.maxX);
                py = Mth.clamp(cy + ry, box.minY, box.maxY);
            } else {
                py = box.maxY;
                px = Mth.clamp(cx + rx, box.minX, box.maxX);
                pz = Mth.clamp(cz + rz, box.minZ, box.maxZ);
            }

            mc.level.addParticle(AMBIENT_CRIMSON, px, py, pz, 0.0D, 0.03D, 0.0D);
            if (mc.level.random.nextInt(3) == 0) {
                mc.level.addParticle(ParticleTypes.ENCHANT, px, py, pz, 0.0D, 0.15D, 0.0D);
            }
        }
    }

    public static void render(RenderLevelStageEvent event) {
        List<AABB> barriers = clientBarriers;
        if (barriers.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (CastleBarrierManager.canBypass(player)) return;

        Vec3 cam = event.getCamera().getPosition();
        Vec3 focus = player.getEyePosition(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        float time = (mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.06F;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.mulPose(new Matrix4f(event.getModelViewMatrix()));
        poseStack.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
        Matrix4f mat = poseStack.last().pose();

        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean anyEmitted = false;

        for (AABB box : barriers) {
            double distSq = CastleBarrierManager.distanceToBoxSqr(box, focus.x, focus.y, focus.z);
            if (distSq > RENDER_DISTANCE * RENDER_DISTANCE) continue;

            // X faces (West = minX, East = maxX)
            anyEmitted |= renderFaceX(builder, mat, box.minX, box.minY, box.maxY, box.minZ, box.maxZ, focus, time);
            anyEmitted |= renderFaceX(builder, mat, box.maxX, box.minY, box.maxY, box.minZ, box.maxZ, focus, time);
            // Z faces (North = minZ, South = maxZ)
            anyEmitted |= renderFaceZ(builder, mat, box.minZ, box.minX, box.maxX, box.minY, box.maxY, focus, time);
            anyEmitted |= renderFaceZ(builder, mat, box.maxZ, box.minX, box.maxX, box.minY, box.maxY, focus, time);
            // Y faces (Roof = maxY, Floor = minY)
            anyEmitted |= renderFaceY(builder, mat, box.maxY, box.minX, box.maxX, box.minZ, box.maxZ, focus, time);
            anyEmitted |= renderFaceY(builder, mat, box.minY, box.minX, box.maxX, box.minZ, box.maxZ, focus, time);
        }

        MeshData mesh = builder.build();
        if (anyEmitted && mesh != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);

            BufferUploader.drawWithShader(mesh);

            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }

        poseStack.popPose();
    }

    private static boolean renderFaceX(BufferBuilder b, Matrix4f mat, double x,
                                       double minY, double maxY, double minZ, double maxZ,
                                       Vec3 focus, float time) {
        double planeDist = Math.abs(focus.x - x);
        double clampedY = Mth.clamp(focus.y, minY, maxY);
        double clampedZ = Mth.clamp(focus.z, minZ, maxZ);
        double dy = focus.y - clampedY;
        double dz = focus.z - clampedZ;
        double dist = Math.sqrt(planeDist * planeDist + dy * dy + dz * dz);
        if (dist > RENDER_DISTANCE) return false;

        float planeProximity = (float) Mth.clamp(1.0D - dist / RENDER_DISTANCE, 0.0D, 1.0D);
        double y0 = Math.max(minY, Math.floor((clampedY - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double y1 = Math.min(maxY, Math.ceil((clampedY + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double z0 = Math.max(minZ, Math.floor((clampedZ - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double z1 = Math.min(maxZ, Math.ceil((clampedZ + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        if (y0 >= y1 || z0 >= z1) return false;

        boolean emitted = false;
        for (double y = y0; y < y1; y += CELL_SIZE) {
            double ny = Math.min(y + CELL_SIZE, y1);
            double cy = (y + ny) * 0.5D;
            for (double z = z0; z < z1; z += CELL_SIZE) {
                double nz = Math.min(z + CELL_SIZE, z1);
                double cz = (z + nz) * 0.5D;
                float cellAlpha = computeCellAlpha(planeProximity, cy - clampedY, cz - clampedZ, y, z, time);
                if (cellAlpha <= 0.015F) continue;

                float wave = 0.5F + 0.5F * Mth.sin((float) (z * 0.45D - y * 0.35D) + time * 1.4F);
                float r = Mth.lerp(wave, 0.72F, 0.98F);
                float g = Mth.lerp(wave, 0.04F, 0.16F);
                float bl = Mth.lerp(wave, 0.16F, 0.38F);

                emitQuadX(b, mat, (float) x, (float) y, (float) ny, (float) z, (float) nz, r, g, bl, cellAlpha * 0.42F);

                // Twilight-Forest-style shimmering inner diamond rune glyph inside active cells
                int ix = Mth.floor(y / CELL_SIZE);
                int iz = Mth.floor(z / CELL_SIZE);
                if (((ix + iz) & 1) == 0) {
                    float hy = (float) ((ny - y) * 0.36D);
                    float hz = (float) ((nz - z) * 0.36D);
                    float runeAlpha = Math.min(0.85F, cellAlpha * (0.48F + 0.35F * wave));
                    emitDiamondX(b, mat, (float) x, (float) cy, (float) cz, hy, hz, 1.0F, 0.32F, 0.46F, runeAlpha);
                }
                emitted = true;
            }
        }
        return emitted;
    }

    private static boolean renderFaceZ(BufferBuilder b, Matrix4f mat, double z,
                                       double minX, double maxX, double minY, double maxY,
                                       Vec3 focus, float time) {
        double planeDist = Math.abs(focus.z - z);
        double clampedX = Mth.clamp(focus.x, minX, maxX);
        double clampedY = Mth.clamp(focus.y, minY, maxY);
        double dx = focus.x - clampedX;
        double dy = focus.y - clampedY;
        double dist = Math.sqrt(planeDist * planeDist + dx * dx + dy * dy);
        if (dist > RENDER_DISTANCE) return false;

        float planeProximity = (float) Mth.clamp(1.0D - dist / RENDER_DISTANCE, 0.0D, 1.0D);
        double x0 = Math.max(minX, Math.floor((clampedX - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double x1 = Math.min(maxX, Math.ceil((clampedX + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double y0 = Math.max(minY, Math.floor((clampedY - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double y1 = Math.min(maxY, Math.ceil((clampedY + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        if (x0 >= x1 || y0 >= y1) return false;

        boolean emitted = false;
        for (double x = x0; x < x1; x += CELL_SIZE) {
            double nx = Math.min(x + CELL_SIZE, x1);
            double cx = (x + nx) * 0.5D;
            for (double y = y0; y < y1; y += CELL_SIZE) {
                double ny = Math.min(y + CELL_SIZE, y1);
                double cy = (y + ny) * 0.5D;
                float cellAlpha = computeCellAlpha(planeProximity, cx - clampedX, cy - clampedY, x, y, time);
                if (cellAlpha <= 0.015F) continue;

                float wave = 0.5F + 0.5F * Mth.sin((float) (x * 0.45D - y * 0.35D) + time * 1.4F);
                float r = Mth.lerp(wave, 0.72F, 0.98F);
                float g = Mth.lerp(wave, 0.04F, 0.16F);
                float bl = Mth.lerp(wave, 0.16F, 0.38F);

                emitQuadZ(b, mat, (float) z, (float) x, (float) nx, (float) y, (float) ny, r, g, bl, cellAlpha * 0.42F);

                int ix = Mth.floor(x / CELL_SIZE);
                int iy = Mth.floor(y / CELL_SIZE);
                if (((ix + iy) & 1) == 0) {
                    float hx = (float) ((nx - x) * 0.36D);
                    float hy = (float) ((ny - y) * 0.36D);
                    float runeAlpha = Math.min(0.85F, cellAlpha * (0.48F + 0.35F * wave));
                    emitDiamondZ(b, mat, (float) z, (float) cx, (float) cy, hx, hy, 1.0F, 0.32F, 0.46F, runeAlpha);
                }
                emitted = true;
            }
        }
        return emitted;
    }

    private static boolean renderFaceY(BufferBuilder b, Matrix4f mat, double y,
                                       double minX, double maxX, double minZ, double maxZ,
                                       Vec3 focus, float time) {
        double planeDist = Math.abs(focus.y - y);
        double clampedX = Mth.clamp(focus.x, minX, maxX);
        double clampedZ = Mth.clamp(focus.z, minZ, maxZ);
        double dx = focus.x - clampedX;
        double dz = focus.z - clampedZ;
        double dist = Math.sqrt(planeDist * planeDist + dx * dx + dz * dz);
        if (dist > RENDER_DISTANCE) return false;

        float planeProximity = (float) Mth.clamp(1.0D - dist / RENDER_DISTANCE, 0.0D, 1.0D);
        double x0 = Math.max(minX, Math.floor((clampedX - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double x1 = Math.min(maxX, Math.ceil((clampedX + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double z0 = Math.max(minZ, Math.floor((clampedZ - PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        double z1 = Math.min(maxZ, Math.ceil((clampedZ + PATCH_RADIUS) / CELL_SIZE) * CELL_SIZE);
        if (x0 >= x1 || z0 >= z1) return false;

        boolean emitted = false;
        for (double x = x0; x < x1; x += CELL_SIZE) {
            double nx = Math.min(x + CELL_SIZE, x1);
            double cx = (x + nx) * 0.5D;
            for (double z = z0; z < z1; z += CELL_SIZE) {
                double nz = Math.min(z + CELL_SIZE, z1);
                double cz = (z + nz) * 0.5D;
                float cellAlpha = computeCellAlpha(planeProximity, cx - clampedX, cz - clampedZ, x, z, time);
                if (cellAlpha <= 0.015F) continue;

                float wave = 0.5F + 0.5F * Mth.sin((float) (x * 0.45D + z * 0.35D) + time * 1.4F);
                float r = Mth.lerp(wave, 0.72F, 0.98F);
                float g = Mth.lerp(wave, 0.04F, 0.16F);
                float bl = Mth.lerp(wave, 0.16F, 0.38F);

                emitQuadY(b, mat, (float) y, (float) x, (float) nx, (float) z, (float) nz, r, g, bl, cellAlpha * 0.42F);

                int ix = Mth.floor(x / CELL_SIZE);
                int iz = Mth.floor(z / CELL_SIZE);
                if (((ix + iz) & 1) == 0) {
                    float hx = (float) ((nx - x) * 0.36D);
                    float hz = (float) ((nz - z) * 0.36D);
                    float runeAlpha = Math.min(0.85F, cellAlpha * (0.48F + 0.35F * wave));
                    emitDiamondY(b, mat, (float) y, (float) cx, (float) cz, hx, hz, 1.0F, 0.32F, 0.46F, runeAlpha);
                }
                emitted = true;
            }
        }
        return emitted;
    }

    private static float computeCellAlpha(float planeProximity, double du, double dv, double u, double v, float time) {
        double radial = Math.sqrt(du * du + dv * dv);
        if (radial >= PATCH_RADIUS) return 0.0F;
        float radialFade = (float) (1.0D - radial / PATCH_RADIUS);
        radialFade = radialFade * radialFade;
        float pulse = 0.78F + 0.22F * Mth.sin((float) (u * 0.30D + v * 0.30D) + time * 1.25F);
        return Mth.clamp(planeProximity * radialFade * pulse * 1.25F, 0.0F, 1.0F);
    }

    private static void emitQuadX(BufferBuilder b, Matrix4f mat, float x, float y0, float y1, float z0, float z1,
                                  float r, float g, float bl, float a) {
        b.addVertex(mat, x, y0, z0).setColor(r, g, bl, a);
        b.addVertex(mat, x, y1, z0).setColor(r, g, bl, a);
        b.addVertex(mat, x, y1, z1).setColor(r, g, bl, a);
        b.addVertex(mat, x, y0, z1).setColor(r, g, bl, a);
    }

    private static void emitDiamondX(BufferBuilder b, Matrix4f mat, float x, float cy, float cz, float hy, float hz,
                                     float r, float g, float bl, float a) {
        b.addVertex(mat, x, cy + hy, cz).setColor(r, g, bl, a);
        b.addVertex(mat, x, cy, cz + hz).setColor(r, g, bl, a);
        b.addVertex(mat, x, cy - hy, cz).setColor(r, g, bl, a);
        b.addVertex(mat, x, cy, cz - hz).setColor(r, g, bl, a);
    }

    private static void emitQuadZ(BufferBuilder b, Matrix4f mat, float z, float x0, float x1, float y0, float y1,
                                  float r, float g, float bl, float a) {
        b.addVertex(mat, x0, y0, z).setColor(r, g, bl, a);
        b.addVertex(mat, x1, y0, z).setColor(r, g, bl, a);
        b.addVertex(mat, x1, y1, z).setColor(r, g, bl, a);
        b.addVertex(mat, x0, y1, z).setColor(r, g, bl, a);
    }

    private static void emitDiamondZ(BufferBuilder b, Matrix4f mat, float z, float cx, float cy, float hx, float hy,
                                     float r, float g, float bl, float a) {
        b.addVertex(mat, cx, cy + hy, z).setColor(r, g, bl, a);
        b.addVertex(mat, cx + hx, cy, z).setColor(r, g, bl, a);
        b.addVertex(mat, cx, cy - hy, z).setColor(r, g, bl, a);
        b.addVertex(mat, cx - hx, cy, z).setColor(r, g, bl, a);
    }

    private static void emitQuadY(BufferBuilder b, Matrix4f mat, float y, float x0, float x1, float z0, float z1,
                                  float r, float g, float bl, float a) {
        b.addVertex(mat, x0, y, z0).setColor(r, g, bl, a);
        b.addVertex(mat, x1, y, z0).setColor(r, g, bl, a);
        b.addVertex(mat, x1, y, z1).setColor(r, g, bl, a);
        b.addVertex(mat, x0, y, z1).setColor(r, g, bl, a);
    }

    private static void emitDiamondY(BufferBuilder b, Matrix4f mat, float y, float cx, float cz, float hx, float hz,
                                     float r, float g, float bl, float a) {
        b.addVertex(mat, cx + hx, y, cz).setColor(r, g, bl, a);
        b.addVertex(mat, cx, y, cz + hz).setColor(r, g, bl, a);
        b.addVertex(mat, cx - hx, y, cz).setColor(r, g, bl, a);
        b.addVertex(mat, cx, y, cz - hz).setColor(r, g, bl, a);
    }
}
