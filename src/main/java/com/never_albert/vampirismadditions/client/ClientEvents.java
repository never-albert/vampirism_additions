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

    @SubscribeEvent
    public static void onRenderLevelStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer.renderSubmitted(
                event.getPoseStack().last().pose(), event.getProjectionMatrix()
            );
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

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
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

        LocalPlayer player = Minecraft.getInstance().player;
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

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ItemProperties.register(
                ModItems.LEECH_SWORD.get(),
                ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "blood"),
                (stack, level, entity, seed) -> LeechSwordItem.getBlood(stack) > 0 ? 1.0F : 0.0F
            ));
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
