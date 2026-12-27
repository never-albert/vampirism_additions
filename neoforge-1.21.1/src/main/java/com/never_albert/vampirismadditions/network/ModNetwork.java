package com.never_albert.vampirismadditions.network;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.WingStyle;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VampirismAdditions.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetwork {
    private static final String PROTOCOL_VERSION = "3";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(ToggleBatWingsPacket.TYPE, ToggleBatWingsPacket.STREAM_CODEC, ModNetwork::handleToggleBatWings);
        registrar.playToServer(ToggleWingsOpenPacket.TYPE, ToggleWingsOpenPacket.STREAM_CODEC, ModNetwork::handleToggleWingsOpen);
        registrar.playToServer(SwingWingsPacket.TYPE, SwingWingsPacket.STREAM_CODEC, ModNetwork::handleSwingWings);
        registrar.playToServer(ToggleWingsFlightPacket.TYPE, ToggleWingsFlightPacket.STREAM_CODEC, ModNetwork::handleToggleWingsFlight);
        registrar.playToClient(SyncBatWingsPacket.TYPE, SyncBatWingsPacket.STREAM_CODEC, ModNetwork::handleSyncBatWings);
    }

    public static void syncToTrackingAndSelf(ServerPlayer player) {
        BatWingsData data = ModAttachments.getBatWings(player);
        SyncBatWingsPacket pkt = new SyncBatWingsPacket(
            player.getId(),
            data.isWingsEnabled(),
            data.getWingsState().ordinal(),
            data.getWingStyle().ordinal(),
            data.isWingsRebornFlying()
        );
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, pkt);
    }

    public static void syncTo(ServerPlayer target, ServerPlayer player) {
        BatWingsData data = ModAttachments.getBatWings(player);
        SyncBatWingsPacket pkt = new SyncBatWingsPacket(
            player.getId(),
            data.isWingsEnabled(),
            data.getWingsState().ordinal(),
            data.getWingStyle().ordinal(),
            data.isWingsRebornFlying()
        );
        PacketDistributor.sendToPlayer(target, pkt);
    }

    private static void handleToggleBatWings(ToggleBatWingsPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            BatWingsData data = ModAttachments.getBatWings(player);
            if (!BatWingsData.hasSkill(player)) {
                data.setWingsEnabled(false);
            } else {
                data.setWingsEnabled(!data.isWingsEnabled());
            }
            syncToTrackingAndSelf(player);
        });
    }

    private static void handleToggleWingsOpen(ToggleWingsOpenPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            BatWingsData data = ModAttachments.getBatWings(player);
            data.toggleWings(player);
            syncToTrackingAndSelf(player);
        });
    }

    private static void handleSwingWings(SwingWingsPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            ModAttachments.getBatWings(player).swingWings(player);
        });
    }

    private static void handleToggleWingsFlight(ToggleWingsFlightPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            ModAttachments.getBatWings(player).setWingsRebornFlight(player, msg.flying());
            syncToTrackingAndSelf(player);
        });
    }

    private static void handleSyncBatWings(SyncBatWingsPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player clientPlayer = ctx.player();
            if (clientPlayer == null || clientPlayer.level() == null) return;
            Entity entity = clientPlayer.level().getEntity(msg.entityId());
            if (entity instanceof Player target) {
                BatWingsData data = ModAttachments.getBatWings(target);
                data.setWingStyle(WingStyle.byOrdinal(msg.styleOrdinal()));
                data.setWingsEnabled(msg.wingsEnabled());
                data.setWingsRebornFlying(msg.wingsRebornFlying());
                BatWingsData.WingsState[] values = BatWingsData.WingsState.values();
                int idx = Math.max(0, Math.min(values.length - 1, msg.stateOrdinal()));
                data.setWingsState(values[idx], target.tickCount);
            }
        });
    }

    public record ToggleBatWingsPacket() implements CustomPacketPayload {
        public static final Type<ToggleBatWingsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "toggle_bat_wings"));
        public static final StreamCodec<ByteBuf, ToggleBatWingsPacket> STREAM_CODEC =
            StreamCodec.unit(new ToggleBatWingsPacket());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ToggleWingsOpenPacket() implements CustomPacketPayload {
        public static final Type<ToggleWingsOpenPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "toggle_wings_open"));
        public static final StreamCodec<ByteBuf, ToggleWingsOpenPacket> STREAM_CODEC =
            StreamCodec.unit(new ToggleWingsOpenPacket());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SwingWingsPacket() implements CustomPacketPayload {
        public static final Type<SwingWingsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "swing_wings"));
        public static final StreamCodec<ByteBuf, SwingWingsPacket> STREAM_CODEC =
            StreamCodec.unit(new SwingWingsPacket());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ToggleWingsFlightPacket(boolean flying) implements CustomPacketPayload {
        public static final Type<ToggleWingsFlightPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "toggle_wings_flight"));
        public static final StreamCodec<ByteBuf, ToggleWingsFlightPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ToggleWingsFlightPacket::flying,
            ToggleWingsFlightPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncBatWingsPacket(int entityId, boolean wingsEnabled, int stateOrdinal, int styleOrdinal, boolean wingsRebornFlying) implements CustomPacketPayload {
        public static final Type<SyncBatWingsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "sync_bat_wings"));
        public static final StreamCodec<ByteBuf, SyncBatWingsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncBatWingsPacket::entityId,
            ByteBufCodecs.BOOL, SyncBatWingsPacket::wingsEnabled,
            ByteBufCodecs.VAR_INT, SyncBatWingsPacket::stateOrdinal,
            ByteBufCodecs.VAR_INT, SyncBatWingsPacket::styleOrdinal,
            ByteBufCodecs.BOOL, SyncBatWingsPacket::wingsRebornFlying,
            SyncBatWingsPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
