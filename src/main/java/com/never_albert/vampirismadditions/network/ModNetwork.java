package com.never_albert.vampirismadditions.network;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.capability.WingStyle;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "6";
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
        CHANNEL.registerMessage(id++, ToggleWingsFlightPacket.class,
            ToggleWingsFlightPacket::encode, ToggleWingsFlightPacket::decode, ToggleWingsFlightPacket::handle);
        CHANNEL.registerMessage(id++, DrinkBloodBlockPacket.class,
            DrinkBloodBlockPacket::encode, DrinkBloodBlockPacket::decode, DrinkBloodBlockPacket::handle);
        CHANNEL.registerMessage(id++, SyncBatWingsPacket.class,
            SyncBatWingsPacket::encode, SyncBatWingsPacket::decode, SyncBatWingsPacket::handle);
        CHANNEL.registerMessage(id++, DraculaEventPacket.class,
            DraculaEventPacket::encode, DraculaEventPacket::decode, DraculaEventPacket::handle);
        CHANNEL.registerMessage(id++, SyncBloodMoonPacket.class,
            SyncBloodMoonPacket::encode, SyncBloodMoonPacket::decode, SyncBloodMoonPacket::handle);
        CHANNEL.registerMessage(id++, SetWingStylePacket.class,
            SetWingStylePacket::encode, SetWingStylePacket::decode, SetWingStylePacket::handle);
        CHANNEL.registerMessage(id++, SetFaceCustomizationPacket.class,
            SetFaceCustomizationPacket::encode, SetFaceCustomizationPacket::decode, SetFaceCustomizationPacket::handle);
        CHANNEL.registerMessage(id++, SyncFaceCustomizationPacket.class,
            SyncFaceCustomizationPacket::encode, SyncFaceCustomizationPacket::decode, SyncFaceCustomizationPacket::handle);
        CHANNEL.registerMessage(id++, SyncKingDataPacket.class,
            SyncKingDataPacket::encode, SyncKingDataPacket::decode, SyncKingDataPacket::handle);
    }

    public static void sendBloodMoon(ServerPlayer player, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBloodMoonPacket(active));
    }

    public static void sendBloodMoonToAll(net.minecraft.server.MinecraftServer server, boolean active) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new SyncBloodMoonPacket(active));
    }

    public static void syncKingToTrackingAndSelf(ServerPlayer player) {
        com.never_albert.vampirismadditions.capability.KingProvider.get(player).ifPresent(king ->
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncKingDataPacket(player.getId(), king.isKing(), king.isMarshall(), king.getRoyalSkillPoints(), king.getExtraRegularSkillPoints()))
        );
    }

    public static void syncFaceToTrackingAndSelf(ServerPlayer player) {
        com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(player).ifPresent(face ->
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncFaceCustomizationPacket(player.getId(), face.getEyePosition(), face.getFangPosition(), face.isHideEyes(), face.isHideFangs()))
        );
    }

    public static void sendDraculaEventAdd(ServerPlayer player, java.util.UUID id, float pct, com.never_albert.vampirismadditions.entity.dracula.FightStage stage, boolean invulnerable) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DraculaEventPacket(0, id.getMostSignificantBits(), id.getLeastSignificantBits(), pct, stage.ordinal(), invulnerable));
    }

    public static void sendDraculaEventUpdate(ServerPlayer player, java.util.UUID id, float pct, com.never_albert.vampirismadditions.entity.dracula.FightStage stage, boolean invulnerable) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DraculaEventPacket(1, id.getMostSignificantBits(), id.getLeastSignificantBits(), pct, stage.ordinal(), invulnerable));
    }

    public static void sendDraculaEventRemove(ServerPlayer player, java.util.UUID id) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DraculaEventPacket(2, id.getMostSignificantBits(), id.getLeastSignificantBits(), 0.0F, 0, false));
    }

    public static void syncToTrackingAndSelf(ServerPlayer player) {
        BatWingsProvider.get(player).ifPresent(data -> {
            SyncBatWingsPacket pkt = new SyncBatWingsPacket(
                player.getId(),
                data.isWingsEnabled(),
                data.getWingsState(),
                data.getWingStyle().ordinal(),
                data.isWingsRebornFlying()
            );
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
        });
        syncFaceToTrackingAndSelf(player);
        syncKingToTrackingAndSelf(player);
    }

    public static void syncTo(ServerPlayer target, ServerPlayer player) {
        BatWingsProvider.get(player).ifPresent(data -> {
            SyncBatWingsPacket pkt = new SyncBatWingsPacket(
                player.getId(),
                data.isWingsEnabled(),
                data.getWingsState(),
                data.getWingStyle().ordinal(),
                data.isWingsRebornFlying()
            );
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> target), pkt);
        });
        com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(player).ifPresent(face ->
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> target),
                new SyncFaceCustomizationPacket(player.getId(), face.getEyePosition(), face.getFangPosition(), face.isHideEyes(), face.isHideFangs()))
        );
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

    public static class ToggleWingsFlightPacket {
        private final boolean flying;

        public ToggleWingsFlightPacket(boolean flying) {
            this.flying = flying;
        }

        public static void encode(ToggleWingsFlightPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.flying);
        }

        public static ToggleWingsFlightPacket decode(FriendlyByteBuf buf) {
            return new ToggleWingsFlightPacket(buf.readBoolean());
        }

        public static void handle(ToggleWingsFlightPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                BatWingsProvider.get(player).ifPresent(data -> {
                    data.setWingsRebornFlight(player, msg.flying);
                    syncToTrackingAndSelf(player);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static boolean tryDrinkBloodBlock(ServerPlayer player, BlockPos pos) {
        if (!player.isShiftKeyDown()) return false;
        if (pos.distToCenterSqr(player.position()) > 36.0D) return false;
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.BLOOD.get()) || !level.getFluidState(pos).isSource()) return false;

        return VampirePlayer.getOpt(player).map(vampire -> {
            if (vampire.getLevel() <= 0 || !vampire.getBloodStats().needsBlood()) return false;
            int amount = 3 + player.getRandom().nextInt(2); // 3-4 blood
            vampire.drinkBlood(amount, 0.3F, false, new DrinkBloodContext(state, pos));
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.9F, 0.9F + player.getRandom().nextFloat() * 0.2F);
            level.sendParticles(new DustParticleOptions(new Vector3f(0.65F, 0.04F, 0.06F), 1.1F),
                pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, 12, 0.25D, 0.15D, 0.25D, 0.02D);
            return true;
        }).orElse(false);
    }

    public static class DrinkBloodBlockPacket {
        private final long posLong;

        public DrinkBloodBlockPacket(long posLong) {
            this.posLong = posLong;
        }

        public static void encode(DrinkBloodBlockPacket msg, FriendlyByteBuf buf) {
            buf.writeVarLong(msg.posLong);
        }

        public static DrinkBloodBlockPacket decode(FriendlyByteBuf buf) {
            return new DrinkBloodBlockPacket(buf.readVarLong());
        }

        public static void handle(DrinkBloodBlockPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    tryDrinkBloodBlock(player, BlockPos.of(msg.posLong));
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncBatWingsPacket {
        private final int entityId;
        private final boolean wingsEnabled;
        private final BatWingsData.WingsState state;
        private final int styleOrdinal;
        private final boolean wingsRebornFlying;

        public SyncBatWingsPacket(int entityId, boolean wingsEnabled, BatWingsData.WingsState state, int styleOrdinal, boolean wingsRebornFlying) {
            this.entityId = entityId;
            this.wingsEnabled = wingsEnabled;
            this.state = state;
            this.styleOrdinal = styleOrdinal;
            this.wingsRebornFlying = wingsRebornFlying;
        }

        public static void encode(SyncBatWingsPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeBoolean(msg.wingsEnabled);
            buf.writeEnum(msg.state);
            buf.writeVarInt(msg.styleOrdinal);
            buf.writeBoolean(msg.wingsRebornFlying);
        }

        public static SyncBatWingsPacket decode(FriendlyByteBuf buf) {
            return new SyncBatWingsPacket(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readEnum(BatWingsData.WingsState.class),
                buf.readVarInt(),
                buf.readBoolean()
            );
        }

        public static void handle(SyncBatWingsPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                if (Minecraft.getInstance().level == null) return;
                Entity entity = Minecraft.getInstance().level.getEntity(msg.entityId);
                if (entity instanceof Player player) {
                    BatWingsProvider.get(player).ifPresent(data -> {
                        data.setWingStyle(WingStyle.byOrdinal(msg.styleOrdinal));
                        data.setWingsEnabled(msg.wingsEnabled);
                        data.setWingsRebornFlying(msg.wingsRebornFlying);
                        data.setWingsState(msg.state, player.tickCount);
                    });
                }
            }));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class DraculaEventPacket {
        private final int op;
        private final long idMost;
        private final long idLeast;
        private final float percentage;
        private final int stageOrdinal;
        private final boolean invulnerable;

        public DraculaEventPacket(int op, long idMost, long idLeast, float percentage, int stageOrdinal, boolean invulnerable) {
            this.op = op;
            this.idMost = idMost;
            this.idLeast = idLeast;
            this.percentage = percentage;
            this.stageOrdinal = stageOrdinal;
            this.invulnerable = invulnerable;
        }

        public static void encode(DraculaEventPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.op);
            buf.writeLong(msg.idMost);
            buf.writeLong(msg.idLeast);
            buf.writeFloat(msg.percentage);
            buf.writeVarInt(msg.stageOrdinal);
            buf.writeBoolean(msg.invulnerable);
        }

        public static DraculaEventPacket decode(FriendlyByteBuf buf) {
            return new DraculaEventPacket(
                buf.readVarInt(),
                buf.readLong(),
                buf.readLong(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readBoolean()
            );
        }

        public static void handle(DraculaEventPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.client.DraculaEventOverlay.handlePacket(
                    msg.op,
                    new java.util.UUID(msg.idMost, msg.idLeast),
                    msg.percentage,
                    com.never_albert.vampirismadditions.entity.dracula.FightStage.byOrdinal(msg.stageOrdinal),
                    msg.invulnerable
                )
            ));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncBloodMoonPacket {
        private final boolean active;
        public SyncBloodMoonPacket(boolean active) { this.active = active; }
        public static void encode(SyncBloodMoonPacket msg, FriendlyByteBuf buf) { buf.writeBoolean(msg.active); }
        public static SyncBloodMoonPacket decode(FriendlyByteBuf buf) { return new SyncBloodMoonPacket(buf.readBoolean()); }
        public static void handle(SyncBloodMoonPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.bloodmoon.BloodMoonClientState.setActive(msg.active)
            ));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SetWingStylePacket {
        private final int styleOrdinal;
        public SetWingStylePacket(int styleOrdinal) { this.styleOrdinal = styleOrdinal; }
        public static void encode(SetWingStylePacket msg, FriendlyByteBuf buf) { buf.writeVarInt(msg.styleOrdinal); }
        public static SetWingStylePacket decode(FriendlyByteBuf buf) { return new SetWingStylePacket(buf.readVarInt()); }
        public static void handle(SetWingStylePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                WingStyle[] styles = WingStyle.values();
                if (msg.styleOrdinal < 0 || msg.styleOrdinal >= styles.length) return;
                BatWingsProvider.get(player).ifPresent(data -> {
                    data.setWingStyle(styles[msg.styleOrdinal]);
                    syncToTrackingAndSelf(player);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SetFaceCustomizationPacket {
        private final int eyePosition, fangPosition;
        private final boolean hideEyes, hideFangs;
        public SetFaceCustomizationPacket(int eyePosition, int fangPosition, boolean hideEyes, boolean hideFangs) {
            this.eyePosition = eyePosition; this.fangPosition = fangPosition;
            this.hideEyes = hideEyes; this.hideFangs = hideFangs;
        }
        public static void encode(SetFaceCustomizationPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.eyePosition); buf.writeVarInt(msg.fangPosition);
            buf.writeBoolean(msg.hideEyes); buf.writeBoolean(msg.hideFangs);
        }
        public static SetFaceCustomizationPacket decode(FriendlyByteBuf buf) {
            return new SetFaceCustomizationPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }
        public static void handle(SetFaceCustomizationPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(player).ifPresent(face -> {
                    face.setEyePosition(msg.eyePosition); face.setFangPosition(msg.fangPosition);
                    face.setHideEyes(msg.hideEyes); face.setHideFangs(msg.hideFangs);
                    syncFaceToTrackingAndSelf(player);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncFaceCustomizationPacket {
        private final int entityId, eyePosition, fangPosition;
        private final boolean hideEyes, hideFangs;
        public SyncFaceCustomizationPacket(int entityId, int eyePosition, int fangPosition, boolean hideEyes, boolean hideFangs) {
            this.entityId = entityId; this.eyePosition = eyePosition; this.fangPosition = fangPosition;
            this.hideEyes = hideEyes; this.hideFangs = hideFangs;
        }
        public static void encode(SyncFaceCustomizationPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId); buf.writeVarInt(msg.eyePosition); buf.writeVarInt(msg.fangPosition);
            buf.writeBoolean(msg.hideEyes); buf.writeBoolean(msg.hideFangs);
        }
        public static SyncFaceCustomizationPacket decode(FriendlyByteBuf buf) {
            return new SyncFaceCustomizationPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }
        public static void handle(SyncFaceCustomizationPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                var level = Minecraft.getInstance().level;
                if (level == null) return;
                Entity entity = level.getEntity(msg.entityId);
                if (entity instanceof Player target) {
                    com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(target).ifPresent(face -> {
                        face.setEyePosition(msg.eyePosition); face.setFangPosition(msg.fangPosition);
                        face.setHideEyes(msg.hideEyes); face.setHideFangs(msg.hideFangs);
                    });
                }
            }));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncKingDataPacket {
        private final int entityId, royalSkillPoints, extraRegularSkillPoints;
        private final boolean isKing, isMarshall;
        public SyncKingDataPacket(int entityId, boolean isKing, boolean isMarshall, int royalSkillPoints, int extraRegularSkillPoints) {
            this.entityId = entityId; this.isKing = isKing; this.isMarshall = isMarshall;
            this.royalSkillPoints = royalSkillPoints; this.extraRegularSkillPoints = extraRegularSkillPoints;
        }
        public static void encode(SyncKingDataPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId); buf.writeBoolean(msg.isKing); buf.writeBoolean(msg.isMarshall);
            buf.writeVarInt(msg.royalSkillPoints); buf.writeVarInt(msg.extraRegularSkillPoints);
        }
        public static SyncKingDataPacket decode(FriendlyByteBuf buf) {
            return new SyncKingDataPacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
        }
        public static void handle(SyncKingDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                var level = Minecraft.getInstance().level;
                if (level == null) return;
                Entity entity = level.getEntity(msg.entityId);
                if (entity instanceof Player target) {
                    com.never_albert.vampirismadditions.capability.KingProvider.get(target).ifPresent(king -> {
                        king.setKing(msg.isKing); king.setMarshall(msg.isMarshall);
                        king.setRoyalSkillPoints(msg.royalSkillPoints);
                        king.setExtraRegularSkillPoints(msg.extraRegularSkillPoints);
                    });
                }
            }));
            ctx.get().setPacketHandled(true);
        }
    }
}
