package com.never_albert.vampirismadditions.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.client.wings.DraculaWingsLayer;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.client.gui.screens.VampirismContainerScreen;
import de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT)
public class ClientEvents {
    public static final KeyMapping TOGGLE_WINGS_KEY = new KeyMapping(
        "key.vampirism_additions.toggle_wings",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_COMMA,
        "key.categories.vampirism_additions"
    );

    public static final KeyMapping WINGS_FLY_KEY = new KeyMapping(
        "key.vampirism_additions.wings_fly",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_LEFT_ALT,
        "key.categories.vampirism_additions"
    );

    private static boolean wasJumpDown = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer.tickClient();
        com.never_albert.vampirismadditions.client.renderer.CastleBarrierRenderer.tickClient();
        com.never_albert.vampirismadditions.client.overlay.SunBlindOverlay.tickClient();
        com.never_albert.vampirismadditions.bloodmoon.BloodMoonClientState.tick();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            wasJumpDown = false;
            return;
        }

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean jumpPressed = jumpDown && !wasJumpDown && mc.screen == null;
        wasJumpDown = jumpDown;

        BatWingsProvider.get(player).ifPresent(data -> {
            while (TOGGLE_WINGS_KEY.consumeClick()) {
                if (mc.screen == null && data.canUseWings(player)) {
                    data.toggleWings(player);
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.ToggleWingsOpenPacket());
                }
            }

            while (WINGS_FLY_KEY.consumeClick()) {
                if (mc.screen == null && data.getWingStyle().isWingsReborn() && data.wingsFunctionalOpen() && data.canUseWings(player)) {
                    data.toggleWingsRebornFlight(player);
                    ModNetwork.CHANNEL.sendToServer(new ModNetwork.ToggleWingsFlightPacket(data.isWingsRebornFlying()));
                }
            }

            if (data.getWingStyle().isWingsReborn() && data.isWingsRebornFlying() && data.getTimeFlying() >= 20 && player.onGround()) {
                data.setWingsRebornFlight(player, false);
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ToggleWingsFlightPacket(false));
            }

            if (!data.getWingStyle().isWingsReborn() && jumpPressed && !player.onGround() && !player.isInWater() && data.wingsFunctionalOpen() && data.canUseWings(player)) {
                data.swingWings(player);
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.SwingWingsPacket());
            }
        });
    }

    @SubscribeEvent
    public static void onRightClickEmpty(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        net.minecraft.world.entity.player.Player player = event.getEntity();
        if (!player.isShiftKeyDown()) return;
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        net.minecraft.world.phys.BlockHitResult fluidHit = player.level().clip(
            new net.minecraft.world.level.ClipContext(eye, eye.add(look.scale(4.5D)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY, player));
        if (fluidHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
            && player.level().getBlockState(fluidHit.getBlockPos()).is(com.never_albert.vampirismadditions.registry.ModBlocks.BLOOD.get())
            && player.level().getFluidState(fluidHit.getBlockPos()).isSource()) {
            ModNetwork.CHANNEL.sendToServer(new ModNetwork.DrinkBloodBlockPacket(fluidHit.getBlockPos().asLong()));
        }
    }

    private static final ResourceLocation BLOOD_MOON_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/environment/bloodmoon.png");

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        float progress = com.never_albert.vampirismadditions.bloodmoon.BloodMoonClientState.getProgress((float) event.getPartialTick());
        if (progress <= 0.001F) return;
        float targetR = 0.35F;
        float targetG = 0.03F;
        float targetB = 0.04F;
        event.setRed(Mth.lerp(progress * 0.85F, event.getRed(), targetR));
        event.setGreen(Mth.lerp(progress * 0.85F, event.getGreen(), targetG));
        event.setBlue(Mth.lerp(progress * 0.85F, event.getBlue(), targetB));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) {
            renderBloodMoonSky(event);
        } else if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            com.never_albert.vampirismadditions.client.renderer.CastleBarrierRenderer.render(event);
        } else if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer.renderSubmitted(
                event.getPoseStack().last().pose(), event.getProjectionMatrix()
            );
        }
    }

    @SubscribeEvent
    public static void onClientLoggingOut(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.never_albert.vampirismadditions.client.renderer.CastleBarrierRenderer.clear();
        com.never_albert.vampirismadditions.client.overlay.SunBlindOverlay.clear();
        com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.clearClient();
    }

    @SubscribeEvent
    public static void onInfectionItemTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        net.minecraft.world.item.ItemStack stack = event.getItemStack();
        if (stack.is(de.teamlapen.vampirism.core.ModItems.VAMPIRE_FANG.get())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.vampirism_additions.vampire_fang.duration")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        } else if (stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_SANGUINARE.get())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.vampirism_additions.injection_sanguinare.duration")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    private static void renderBloodMoonSky(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;
        float partialTick = event.getPartialTick();
        float progress = com.never_albert.vampirismadditions.bloodmoon.BloodMoonClientState.getProgress(partialTick);
        if (progress <= 0.01F) return;

        com.mojang.blaze3d.vertex.PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90.0F));
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(mc.level.getTimeOfDay(partialTick) * 360.0F));

        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, BLOOD_MOON_TEXTURE);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, progress);

        float size = 20.0F * (1.0F + 0.85F * progress);
        float y = -100.0F;
        org.joml.Matrix4f mat = poseStack.last().pose();
        com.mojang.blaze3d.vertex.BufferBuilder builder = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX);
        builder.vertex(mat, -size, y, size).uv(0.0F, 1.0F).endVertex();
        builder.vertex(mat, size, y, size).uv(1.0F, 1.0F).endVertex();
        builder.vertex(mat, size, y, -size).uv(1.0F, 0.0F).endVertex();
        builder.vertex(mat, -size, y, -size).uv(0.0F, 0.0F).endVertex();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(builder.end());

        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof de.teamlapen.vampirism.client.gui.screens.VampirePlayerAppearanceScreen) {
            event.setNewScreen(new com.never_albert.vampirismadditions.client.gui.appearance.ModernVampireAppearanceScreen(
                Minecraft.getInstance().screen
            ));
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (Minecraft.getInstance().cameraEntity instanceof net.minecraft.world.entity.player.Player player) {
            BatWingsProvider.get(player).ifPresent(data -> {
                if (!data.getWingStyle().isWingsReborn()) return;
                float delta = (float) event.getPartialTick();
                float amt = data.getFlyingAmount(delta);
                if (amt > 0.0F) {
                    float roll = Mth.rotLerp(delta, player.yBodyRotO - player.yRotO, player.yBodyRot - player.getYRot());
                    event.setRoll(Mth.rotLerp(amt, 0.0F, -roll * 0.25F));
                }
            });
        }
    }

    private static final ResourceLocation HERITAGE_BTN_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/sprites/widget/heritage.png");
    private static final ResourceLocation HERITAGE_BTN_HL_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/sprites/widget/heritage_highlighted.png");

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST, receiveCanceled = true)
    public static void onClientRightClickLectern(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        net.minecraft.world.entity.player.Player player = event.getEntity();
        if (player.isSecondaryUseActive() && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) return;
        net.minecraft.world.level.block.state.BlockState state = event.getLevel().getBlockState(event.getPos());
        if (state.getBlock() instanceof net.minecraft.world.level.block.LecternBlock && state.getValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK)) {
            ModNetwork.sendReadLectern(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getScreen() instanceof VampirismContainerScreen containerScreen && player != null && de.teamlapen.vampirism.util.Helper.isVampire(player)) {
            int bx = containerScreen.getGuiLeft() + containerScreen.getXSize() + 2;
            int by = containerScreen.getGuiTop() + 4;
            Button heritageBtn = new Button(bx, by, 20, 20, Component.empty(),
                btn -> com.never_albert.vampirismadditions.client.gui.heritage.HeritageClientHooks.openOwnScreen(containerScreen),
                java.util.function.Supplier::get) {
                @Override
                public void renderWidget(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    graphics.blit(this.isHoveredOrFocused() ? HERITAGE_BTN_HL_TEX : HERITAGE_BTN_TEX,
                        this.getX(), this.getY(), 0, 0, 20, 20, 20, 20);
                }
            };
            heritageBtn.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.translatable("gui.vampirism_additions.faction_menu.heritage")));
            event.addListener(heritageBtn);
        }

        int x;
        int y;
        if (event.getScreen() instanceof VampirismContainerScreen containerScreen) {
            x = containerScreen.getGuiLeft() + (containerScreen.getXSize() - 120) / 2;
            y = containerScreen.getGuiTop() + containerScreen.getYSize() + 4;
        } else if (event.getScreen() instanceof SkillsScreen skillsScreen) {
            x = (skillsScreen.width - 120) / 2;
            y = (skillsScreen.height + SkillsScreen.SCREEN_HEIGHT) / 2 + 4;
        } else {
            return;
        }

        if (player == null || !BatWingsData.hasSkill(player)) return;

        BatWingsProvider.get(player).ifPresent(data -> {
            Button toggleBtn = Button.builder(getToggleLabel(data.isWingsEnabled()), btn -> {
                boolean next = !data.isWingsEnabled();
                data.setWingsEnabled(next);
                btn.setMessage(getToggleLabel(next));
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.ToggleBatWingsPacket());
            }).bounds(x, y, 120, 20).build();

            event.addListener(toggleBtn);
        });
    }

    private static Component getToggleLabel(boolean enabled) {
        return Component.translatable(enabled ? "gui.vampirism_additions.wings.on" : "gui.vampirism_additions.wings.off");
    }

    private static boolean isBaronMinion(net.minecraft.world.entity.LivingEntity entity) {
        if (!(entity instanceof de.teamlapen.vampirism.entity.vampire.BasicVampireEntity)) return false;
        var speedAttr = entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        return speedAttr != null && speedAttr.getModifier(com.never_albert.vampirismadditions.event.CommonEvents.BARON_MINION_SPEED_UUID) != null;
    }

    @SubscribeEvent
    public static void onRenderLivingPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (isBaronMinion(event.getEntity())) {
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(0.62F, 0.62F, 0.62F);
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        if (isBaronMinion(event.getEntity())) {
            event.getPoseStack().popPose();
        }
    }

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(
                    ModItems.LEECH_SWORD.get(),
                    ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "blood"),
                    (stack, level, entity, seed) -> LeechSwordItem.getBlood(stack) > 0 ? 1.0F : 0.0F
                );
                ItemProperties.register(
                    ModItems.POWER_INJECTION.get(),
                    ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "filled"),
                    (stack, level, entity, seed) -> com.never_albert.vampirismadditions.item.PowerInjectionItem.getFilledState(stack)
                );
                ItemProperties.register(
                    ModItems.QUARREL_POUCH.get(),
                    ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "fullness"),
                    (stack, level, entity, seed) -> com.never_albert.vampirismadditions.item.QuarrelPouchItem.getFullnessTier(stack)
                );
                net.minecraft.client.gui.screens.MenuScreens.register(
                    com.never_albert.vampirismadditions.registry.ModMenus.INFUSER_MENU.get(),
                    com.never_albert.vampirismadditions.client.gui.InfuserScreen::new
                );
            });
        }

        @SubscribeEvent
        public static void onRegisterItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
            event.register((stack, tintIndex) -> {
                if (tintIndex != 0) return -1;
                return net.minecraft.world.item.alchemy.PotionUtils.getColor(stack);
            }, ModItems.SERUM_INJECTION.get());
            event.register((stack, tintIndex) -> {
                if (tintIndex == 1 && stack.getItem() instanceof com.never_albert.vampirismadditions.item.CustomQuarrelItem q) {
                    return q.getQuarrelType().tipColor;
                }
                return -1;
            }, ModItems.QUARREL_BLEEDING.get(), ModItems.QUARREL_GARLIC.get());
        }

        @SubscribeEvent
        public static void onRegisterParticles(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(
                com.never_albert.vampirismadditions.registry.ModParticles.HERITAGE_GLYPH.get(),
                com.never_albert.vampirismadditions.client.particle.HeritageGlyphParticleProvider::new
            );
            event.registerSpriteSet(
                com.never_albert.vampirismadditions.registry.ModParticles.SANGUINARE.get(),
                com.never_albert.vampirismadditions.client.particle.SanguinareParticle.Provider::new
            );
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_WINGS_KEY);
            event.register(WINGS_FLY_KEY);
        }

        @SubscribeEvent
        public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.ColoredCloakModel.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.ColoredCloakModel::createLayer
            );
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.GhostModel.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.GhostModel::createBodyLayer
            );
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase1Model.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase1Model::createBodyLayer
            );
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase2Model.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase2Model::createBodyLayer
            );
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase3Model.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase3Model::createBodyLayer
            );
            event.registerLayerDefinition(
                com.never_albert.vampirismadditions.client.model.dracula.FlyingNeedleModel.LAYER_LOCATION,
                com.never_albert.vampirismadditions.client.model.dracula.FlyingNeedleModel::createBodyLayer
            );
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModBlockEntities.BLOOD_ALTAR.get(), BloodAltarRenderer::new);
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.DRACULA.get(),
                com.never_albert.vampirismadditions.client.renderer.DraculaRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.FLYING_SWORD.get(),
                com.never_albert.vampirismadditions.client.renderer.FlyingSwordRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.FLYING_NEEDLE.get(),
                com.never_albert.vampirismadditions.client.renderer.FlyingNeedleRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.BLOOD_PROJECTILE.get(),
                de.teamlapen.vampirism.client.renderer.entity.DarkBloodProjectileRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.GHOST.get(),
                com.never_albert.vampirismadditions.client.renderer.GhostRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.WEREWOLF_HUNTER.get(),
                com.never_albert.vampirismadditions.client.renderer.WerewolfHunterRenderer::new
            );
            event.registerEntityRenderer(
                com.never_albert.vampirismadditions.registry.ModEntities.SIT.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new
            );
        }

        @SubscribeEvent
        public static void onRegisterShaders(net.minecraftforge.client.event.RegisterShadersEvent event) throws java.io.IOException {
            event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                    event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "dracula_mist"),
                    com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer::setMistShader
            );
        }

        @SubscribeEvent
        public static void onRegisterGuiOverlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("dracula_boss_bar", DraculaEventOverlay::render);
            event.registerAboveAll("sun_blind", com.never_albert.vampirismadditions.client.overlay.SunBlindOverlay::render);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) {
                    renderer.addLayer(new DraculaWingsLayer(renderer));
                }
            }
        }
    }
}
