package com.never_albert.vampirismadditions.client.wings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.capability.WingStyle;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

public final class DraculaWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Map<WingStyle, ResourceLocation> TEXTURES = new EnumMap<>(WingStyle.class);

    static {
        for (WingStyle style : WingStyle.values()) {
            TEXTURES.put(style, ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, style.getTexturePath()));
        }
    }

    private final DraculaWingsModel classicModel;
    private final DraculaWingsModel gothicModel;
    private final WingsRebornModel avianModel;
    private final WingsRebornModel insectoidModel;

    public DraculaWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        this.classicModel = new DraculaWingsModel(DraculaWingsModel.createClassicLayer().bakeRoot());
        this.gothicModel = new DraculaWingsModel(DraculaWingsModel.createLayer().bakeRoot());
        this.avianModel = new WingsRebornModel(WingsRebornModel.createAvianLayer().bakeRoot(), false);
        this.insectoidModel = new WingsRebornModel(WingsRebornModel.createInsectoidLayer().bakeRoot(), true);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;

        BatWingsProvider.get(player).ifPresent(data -> {
            if (data.getWingsState() == BatWingsData.WingsState.CLOSED) return;

            WingStyle style = data.getWingStyle();
            ResourceLocation texture = TEXTURES.get(style);
            VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));

            poseStack.pushPose();
            getParentModel().body.translateAndRotate(poseStack);
            if (style.isWingsReborn()) {
                WingsRebornModel rebornModel = style.isInsectoid() ? this.insectoidModel : this.avianModel;
                rebornModel.setupAnim(data, ageInTicks, partialTick);
                poseStack.translate(0.0D, -0.22D, 0.08D);
                rebornModel.render(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);
            } else {
                DraculaWingsModel model = (style == WingStyle.DRACULA) ? this.classicModel : this.gothicModel;
                model.setupWingsAnim(data, player, limbSwing, limbSwingAmount, ageInTicks);
                poseStack.translate(0.0D, -0.75D, 0.2D);
                model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY,
                    1.0F, 1.0F, 1.0F, 1.0F);
            }
            poseStack.popPose();
        });
    }
}
