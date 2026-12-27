package com.never_albert.vampirismadditions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.never_albert.vampirismadditions.blockentity.BloodAltarBlockEntity;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BloodAltarRenderer implements BlockEntityRenderer<BloodAltarBlockEntity> {
    private static final int CRIMSON_ARGB = 0xFFD10F14;

    public BloodAltarRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BloodAltarBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!be.isOccupied()) return;

        // Render the Leech Sword embedded blade-down in the altar
        ItemStack sword = new ItemStack(ModItems.LEECH_SWORD.get());
        LeechSwordItem.setBlood(sword, be.getBloodAmount());
        poseStack.pushPose();
        poseStack.translate(0.5D, 1.05D, 0.5D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(135.0F));
        poseStack.scale(0.85F, 0.85F, 0.85F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
            sword, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
        poseStack.popPose();

        // Render crimson beacon beam while blood remains
        if (be.isActive() && be.getLevel() != null) {
            long gameTime = be.getLevel().getGameTime();
            BeaconRenderer.renderBeaconBeam(
                poseStack, buffer, BeaconRenderer.BEAM_LOCATION,
                partialTick, 1.0F, gameTime, 1, 1024,
                CRIMSON_ARGB, 0.16F, 0.22F
            );
        }
    }

    @Override
    public boolean shouldRenderOffScreen(BloodAltarBlockEntity be) {
        return be.isActive();
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(BloodAltarBlockEntity be, Vec3 cameraPos) {
        return Vec3.atCenterOf(be.getBlockPos()).multiply(1.0D, 0.0D, 1.0D)
            .closerThan(cameraPos.multiply(1.0D, 0.0D, 1.0D), this.getViewDistance());
    }

    @Override
    public AABB getRenderBoundingBox(BloodAltarBlockEntity be) {
        return AABB.INFINITE;
    }
}
