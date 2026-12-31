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
    private static final String PROTOCOL_VERSION = "8";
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
        CHANNEL.registerMessage(id++, RequestHeritagePacket.class,
            RequestHeritagePacket::encode, RequestHeritagePacket::decode, RequestHeritagePacket::handle);
        CHANNEL.registerMessage(id++, ReadLecternPacket.class,
            ReadLecternPacket::encode, ReadLecternPacket::decode, ReadLecternPacket::handle);
        CHANNEL.registerMessage(id++, TakeLecternBookPacket.class,
            TakeLecternBookPacket::encode, TakeLecternBookPacket::decode, TakeLecternBookPacket::handle);
        CHANNEL.registerMessage(id++, RunAwayPacket.class,
            RunAwayPacket::encode, RunAwayPacket::decode, RunAwayPacket::handle);
        CHANNEL.registerMessage(id++, HeritageDataPacket.class,
            HeritageDataPacket::encode, HeritageDataPacket::decode, HeritageDataPacket::handle);
        CHANNEL.registerMessage(id++, OpenLecternHeritagePacket.class,
            OpenLecternHeritagePacket::encode, OpenLecternHeritagePacket::decode, OpenLecternHeritagePacket::handle);
        CHANNEL.registerMessage(id++, ConfirmRunAwayPacket.class,
            ConfirmRunAwayPacket::encode, ConfirmRunAwayPacket::decode, ConfirmRunAwayPacket::handle);
        CHANNEL.registerMessage(id++, SyncCastleBarriersPacket.class,
            SyncCastleBarriersPacket::encode, SyncCastleBarriersPacket::decode, SyncCastleBarriersPacket::handle);
        CHANNEL.registerMessage(id++, SyncSanguinarePacket.class,
            SyncSanguinarePacket::encode, SyncSanguinarePacket::decode, SyncSanguinarePacket::handle);
    }

    public static void sendSanguinareTotalTicks(ServerPlayer player, int totalTicks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncSanguinarePacket(totalTicks));
    }

    public static void sendCastleBarriers(ServerPlayer player, java.util.List<net.minecraft.world.phys.AABB> barriers) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncCastleBarriersPacket(barriers));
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

    // ==================== Heritage Network (Forge 1.20.1) ====================

    public static void sendRequestHeritage(@org.jetbrains.annotations.Nullable java.util.UUID heritageId, @org.jetbrains.annotations.Nullable String targetName, @org.jetbrains.annotations.Nullable BlockPos lecternPos) {
        CHANNEL.sendToServer(new RequestHeritagePacket(heritageId, targetName, lecternPos));
    }

    public static void sendReadLectern(BlockPos pos) {
        CHANNEL.sendToServer(new ReadLecternPacket(pos));
    }

    public static void sendTakeLecternBook(BlockPos pos) {
        CHANNEL.sendToServer(new TakeLecternBookPacket(pos));
    }

    public static void sendRunAway(BlockPos pos) {
        CHANNEL.sendToServer(new RunAwayPacket(pos));
    }

    public static void sendHeritageData(ServerPlayer player, HeritageDataPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendOpenLecternHeritage(ServerPlayer player, BlockPos pos, boolean canTakeBook) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenLecternHeritagePacket(pos, canTakeBook));
    }

    public static void sendConfirmRunAway(ServerPlayer player, BlockPos pos) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ConfirmRunAwayPacket(pos));
    }

    public record HeritageStaticMember(String id, com.never_albert.vampirismadditions.heritage.HeritageName name, @org.jetbrains.annotations.Nullable String parentId, boolean lostHistory, @org.jetbrains.annotations.Nullable String face) {}

    public record HeritagePlayerMember(java.util.UUID playerId, String playerName, @org.jetbrains.annotations.Nullable java.util.UUID parentPlayerId, @org.jetbrains.annotations.Nullable String parentNpcId) {}

    public static class RequestHeritagePacket {
        private final @org.jetbrains.annotations.Nullable java.util.UUID heritageId;
        private final @org.jetbrains.annotations.Nullable String targetName;
        private final @org.jetbrains.annotations.Nullable BlockPos lecternPos;

        public RequestHeritagePacket(@org.jetbrains.annotations.Nullable java.util.UUID heritageId, @org.jetbrains.annotations.Nullable String targetName, @org.jetbrains.annotations.Nullable BlockPos lecternPos) {
            this.heritageId = heritageId; this.targetName = targetName; this.lecternPos = lecternPos;
        }
        public static void encode(RequestHeritagePacket msg, FriendlyByteBuf buf) {
            buf.writeNullable(msg.heritageId, FriendlyByteBuf::writeUUID);
            buf.writeNullable(msg.targetName, FriendlyByteBuf::writeUtf);
            buf.writeNullable(msg.lecternPos, FriendlyByteBuf::writeBlockPos);
        }
        public static RequestHeritagePacket decode(FriendlyByteBuf buf) {
            return new RequestHeritagePacket(buf.readNullable(FriendlyByteBuf::readUUID), buf.readNullable(FriendlyByteBuf::readUtf), buf.readNullable(FriendlyByteBuf::readBlockPos));
        }
        public static void handle(RequestHeritagePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) com.never_albert.vampirismadditions.heritage.HeritagePacketHandler.handleRequestHeritage(sp, msg.heritageId, msg.targetName, msg.lecternPos);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class ReadLecternPacket {
        private final BlockPos pos;
        public ReadLecternPacket(BlockPos pos) { this.pos = pos; }
        public static void encode(ReadLecternPacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); }
        public static ReadLecternPacket decode(FriendlyByteBuf buf) { return new ReadLecternPacket(buf.readBlockPos()); }
        public static void handle(ReadLecternPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) com.never_albert.vampirismadditions.heritage.HeritageLectern.read(sp, msg.pos);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class TakeLecternBookPacket {
        private final BlockPos pos;
        public TakeLecternBookPacket(BlockPos pos) { this.pos = pos; }
        public static void encode(TakeLecternBookPacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); }
        public static TakeLecternBookPacket decode(FriendlyByteBuf buf) { return new TakeLecternBookPacket(buf.readBlockPos()); }
        public static void handle(TakeLecternBookPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) com.never_albert.vampirismadditions.heritage.HeritageLectern.takeBook(sp, msg.pos);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class RunAwayPacket {
        private final BlockPos pos;
        public RunAwayPacket(BlockPos pos) { this.pos = pos; }
        public static void encode(RunAwayPacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); }
        public static RunAwayPacket decode(FriendlyByteBuf buf) { return new RunAwayPacket(buf.readBlockPos()); }
        public static void handle(RunAwayPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) com.never_albert.vampirismadditions.heritage.HeritageLectern.runAway(sp, msg.pos);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class OpenLecternHeritagePacket {
        private final BlockPos pos;
        private final boolean canTakeBook;
        public OpenLecternHeritagePacket(BlockPos pos, boolean canTakeBook) { this.pos = pos; this.canTakeBook = canTakeBook; }
        public static void encode(OpenLecternHeritagePacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); buf.writeBoolean(msg.canTakeBook); }
        public static OpenLecternHeritagePacket decode(FriendlyByteBuf buf) { return new OpenLecternHeritagePacket(buf.readBlockPos(), buf.readBoolean()); }
        public static void handle(OpenLecternHeritagePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.client.gui.heritage.HeritageClientHooks.handleOpenLectern(msg.pos, msg.canTakeBook)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class ConfirmRunAwayPacket {
        private final BlockPos pos;
        public ConfirmRunAwayPacket(BlockPos pos) { this.pos = pos; }
        public static void encode(ConfirmRunAwayPacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); }
        public static ConfirmRunAwayPacket decode(FriendlyByteBuf buf) { return new ConfirmRunAwayPacket(buf.readBlockPos()); }
        public static void handle(ConfirmRunAwayPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.client.gui.heritage.HeritageClientHooks.handleConfirmRunAway(msg.pos)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record HeritageDataPacket(
        @org.jetbrains.annotations.Nullable String founderName,
        @org.jetbrains.annotations.Nullable com.never_albert.vampirismadditions.heritage.HeritageName heritageName,
        java.util.List<HeritageStaticMember> staticMembers,
        java.util.List<HeritagePlayerMember> members,
        @org.jetbrains.annotations.Nullable java.util.UUID heritageId,
        java.util.List<java.util.UUID> heritageIds,
        boolean currentHeritage,
        @org.jetbrains.annotations.Nullable net.minecraft.network.chat.Component notice
    ) {
        public static void encode(HeritageDataPacket msg, FriendlyByteBuf buf) {
            buf.writeNullable(msg.founderName, FriendlyByteBuf::writeUtf);
            buf.writeNullable(msg.heritageName, (b, n) -> n.write(b));
            buf.writeVarInt(msg.staticMembers.size());
            for (HeritageStaticMember sm : msg.staticMembers) {
                buf.writeUtf(sm.id());
                sm.name().write(buf);
                buf.writeNullable(sm.parentId(), FriendlyByteBuf::writeUtf);
                buf.writeBoolean(sm.lostHistory());
                buf.writeNullable(sm.face(), FriendlyByteBuf::writeUtf);
            }
            buf.writeVarInt(msg.members.size());
            for (HeritagePlayerMember pm : msg.members) {
                buf.writeUUID(pm.playerId());
                buf.writeUtf(pm.playerName());
                buf.writeNullable(pm.parentPlayerId(), FriendlyByteBuf::writeUUID);
                buf.writeNullable(pm.parentNpcId(), FriendlyByteBuf::writeUtf);
            }
            buf.writeNullable(msg.heritageId, FriendlyByteBuf::writeUUID);
            buf.writeVarInt(msg.heritageIds.size());
            for (java.util.UUID id : msg.heritageIds) buf.writeUUID(id);
            buf.writeBoolean(msg.currentHeritage);
            buf.writeNullable(msg.notice, FriendlyByteBuf::writeComponent);
        }

        public static HeritageDataPacket decode(FriendlyByteBuf buf) {
            String founder = buf.readNullable(FriendlyByteBuf::readUtf);
            var hName = buf.readNullable(com.never_albert.vampirismadditions.heritage.HeritageName::read);
            int sn = buf.readVarInt();
            java.util.List<HeritageStaticMember> statics = new java.util.ArrayList<>(sn);
            for (int i = 0; i < sn; i++) {
                statics.add(new HeritageStaticMember(buf.readUtf(), com.never_albert.vampirismadditions.heritage.HeritageName.read(buf),
                    buf.readNullable(FriendlyByteBuf::readUtf), buf.readBoolean(), buf.readNullable(FriendlyByteBuf::readUtf)));
            }
            int pn = buf.readVarInt();
            java.util.List<HeritagePlayerMember> players = new java.util.ArrayList<>(pn);
            for (int i = 0; i < pn; i++) {
                players.add(new HeritagePlayerMember(buf.readUUID(), buf.readUtf(),
                    buf.readNullable(FriendlyByteBuf::readUUID), buf.readNullable(FriendlyByteBuf::readUtf)));
            }
            var hid = buf.readNullable(FriendlyByteBuf::readUUID);
            int hn = buf.readVarInt();
            java.util.List<java.util.UUID> hids = new java.util.ArrayList<>(hn);
            for (int i = 0; i < hn; i++) hids.add(buf.readUUID());
            boolean cur = buf.readBoolean();
            var note = buf.readNullable(FriendlyByteBuf::readComponent);
            return new HeritageDataPacket(founder, hName, statics, players, hid, hids, cur, note);
        }

        public static void handle(HeritageDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.client.gui.heritage.HeritageClientHooks.handleHeritageData(msg)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncCastleBarriersPacket {
        private final java.util.List<net.minecraft.world.phys.AABB> barriers;

        public SyncCastleBarriersPacket(java.util.List<net.minecraft.world.phys.AABB> barriers) {
            this.barriers = barriers;
        }

        public static void encode(SyncCastleBarriersPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.barriers.size());
            for (net.minecraft.world.phys.AABB box : msg.barriers) {
                buf.writeDouble(box.minX);
                buf.writeDouble(box.minY);
                buf.writeDouble(box.minZ);
                buf.writeDouble(box.maxX);
                buf.writeDouble(box.maxY);
                buf.writeDouble(box.maxZ);
            }
        }

        public static SyncCastleBarriersPacket decode(FriendlyByteBuf buf) {
            int count = buf.readVarInt();
            java.util.List<net.minecraft.world.phys.AABB> list = new java.util.ArrayList<>(Math.min(count, 64));
            for (int i = 0; i < count; i++) {
                list.add(new net.minecraft.world.phys.AABB(
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble()
                ));
            }
            return new SyncCastleBarriersPacket(list);
        }

        public static void handle(SyncCastleBarriersPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.client.renderer.CastleBarrierRenderer.setBarriers(msg.barriers)
            ));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncSanguinarePacket {
        private final int totalTicks;

        public SyncSanguinarePacket(int totalTicks) {
            this.totalTicks = totalTicks;
        }

        public static void encode(SyncSanguinarePacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.totalTicks);
        }

        public static SyncSanguinarePacket decode(FriendlyByteBuf buf) {
            return new SyncSanguinarePacket(buf.readVarInt());
        }

        public static void handle(SyncSanguinarePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.setClientTotalTicks(msg.totalTicks)
            ));
            ctx.get().setPacketHandled(true);
        }
    }
}
