package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import de.teamlapen.vampirism.blocks.AltarPillarBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class CommonEvents {
    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            BatWingsProvider provider = new BatWingsProvider();
            event.addCapability(BatWingsProvider.ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (event.getEntity().isShiftKeyDown()
            && state.is(ModBlocks.CHALICE.get())
            && state.getValue(ChaliceBlock.FILLED)
            && event.getUseBlock() != Event.Result.DENY) {
            event.setUseBlock(Event.Result.ALLOW);
            return;
        }
        ItemStack stack = event.getItemStack();
        if (state.is(de.teamlapen.vampirism.core.ModBlocks.ALTAR_PILLAR.get())
            && state.getValue(AltarPillarBlock.TYPE_PROPERTY) == AltarPillarBlock.EnumPillarType.NONE
            && stack.is(Items.END_STONE_BRICKS)) {
            if (!event.getLevel().isClientSide) {
                if (!event.getEntity().getAbilities().instabuild) {
                    stack.shrink(1);
                }
                event.getLevel().setBlockAndUpdate(event.getPos(), ModBlocks.END_ALTAR_PILLAR.get().defaultBlockState());
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        BatWingsProvider.get(event.getOriginal()).ifPresent(oldData ->
            BatWingsProvider.get(event.getEntity()).ifPresent(newData -> {
                newData.copyFrom(oldData);
                if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer serverPlayer) {
                    ModNetwork.syncToTrackingAndSelf(serverPlayer);
                }
            })
        );
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Player player = event.player;
            BatWingsProvider.get(player).ifPresent(data -> {
                boolean wasEnabled = data.isWingsEnabled();
                BatWingsData.WingsState wasState = data.getWingsState();
                boolean wasRebornFlying = data.isWingsRebornFlying();
                data.tick(player);
                if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                    if (wasEnabled != data.isWingsEnabled() || wasState != data.getWingsState() || wasRebornFlying != data.isWingsRebornFlying()) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer tracker) {
            ModNetwork.syncTo(tracker, target);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
        }
    }

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
            event.register(BatWingsData.class);
        }
    }
}
