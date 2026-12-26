package com.never_albert.vampirismadditions.network;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, ToggleBatWingsPacket.class,
            ToggleBatWingsPacket::encode, ToggleBatWingsPacket::decode, ToggleBatWingsPacket::handle);
        CHANNEL.registerMessage(id++, ToggleWingsOpenPacket.class,
            ToggleWingsOpenPacket::encode, ToggleWingsOpenPacket::decode, ToggleWingsOpenPacket::handle);
        CHANNEL.registerMessage(id++, SwingWingsPacket.class,
            SwingWingsPacket::encode, SwingWingsPacket::decode, SwingWingsPacket::handle);
        CHANNEL.registerMessage(id++, SyncBatWingsPacket.class,
            SyncBatWingsPacket::encode, SyncBatWingsPacket::decode, SyncBatWingsPacket::handle);
    }

    public static void syncToTrackingAndSelf(ServerPlayer player) {
        BatWingsProvider.get(player).ifPresent(data -> {
            SyncBatWingsPacket pkt = new SyncBatWingsPacket(player.getId(), data.isWingsEnabled(), data.getWingsState());
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
        });
    }

    public static void syncTo(ServerPlayer target, ServerPlayer player) {
        BatWingsProvider.get(player).ifPresent(data -> {
            SyncBatWingsPacket pkt = new SyncBatWingsPacket(player.getId(), data.isWingsEnabled(), data.getWingsState());
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> target), pkt);
        });
    }

    public static class ToggleBatWingsPacket {
        public static void encode(ToggleBatWingsPacket msg, FriendlyByteBuf buf) {}
        public static ToggleBatWingsPacket decode(FriendlyByteBuf buf) { return new ToggleBatWingsPacket(); }

        public static void handle(ToggleBatWingsPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                BatWingsProvider.get(player).ifPresent(data -> {
                    if (!BatWingsData.hasSkill(player)) {
                        data.setWingsEnabled(false);
                    } else {
                        data.setWingsEnabled(!data.isWingsEnabled());
                    }
                    syncToTrackingAndSelf(player);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class ToggleWingsOpenPacket {
        public static void encode(ToggleWingsOpenPacket msg, FriendlyByteBuf buf) {}
        public static ToggleWingsOpenPacket decode(FriendlyByteBuf buf) { return new ToggleWingsOpenPacket(); }

        public static void handle(ToggleWingsOpenPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                BatWingsProvider.get(player).ifPresent(data -> {
                    data.toggleWings(player);
                    syncToTrackingAndSelf(player);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SwingWingsPacket {
        public static void encode(SwingWingsPacket msg, FriendlyByteBuf buf) {}
        public static SwingWingsPacket decode(FriendlyByteBuf buf) { return new SwingWingsPacket(); }

        public static void handle(SwingWingsPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                BatWingsProvider.get(player).ifPresent(data -> data.swingWings(player));
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncBatWingsPacket {
        private final int entityId;
        private final boolean wingsEnabled;
        private final BatWingsData.WingsState state;

        public SyncBatWingsPacket(int entityId, boolean wingsEnabled, BatWingsData.WingsState state) {
            this.entityId = entityId;
            this.wingsEnabled = wingsEnabled;
            this.state = state;
        }

        public static void encode(SyncBatWingsPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeBoolean(msg.wingsEnabled);
            buf.writeEnum(msg.state);
        }

        public static SyncBatWingsPacket decode(FriendlyByteBuf buf) {
            return new SyncBatWingsPacket(buf.readVarInt(), buf.readBoolean(), buf.readEnum(BatWingsData.WingsState.class));
        }

        public static void handle(SyncBatWingsPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                if (Minecraft.getInstance().level == null) return;
                Entity entity = Minecraft.getInstance().level.getEntity(msg.entityId);
                if (entity instanceof Player player) {
                    BatWingsProvider.get(player).ifPresent(data -> {
                        data.setWingsEnabled(msg.wingsEnabled);
                        data.setWingsState(msg.state, player.tickCount);
                    });
                }
            }));
            ctx.get().setPacketHandled(true);
        }
    }
}
