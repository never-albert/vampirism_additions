package com.never_albert.vampirismadditions.network;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.WingStyle;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VampirismAdditions.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetwork {
    private static final String PROTOCOL_VERSION = "7";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(ToggleBatWingsPacket.TYPE, ToggleBatWingsPacket.STREAM_CODEC, ModNetwork::handleToggleBatWings);
        registrar.playToServer(ToggleWingsOpenPacket.TYPE, ToggleWingsOpenPacket.STREAM_CODEC, ModNetwork::handleToggleWingsOpen);
        registrar.playToServer(SwingWingsPacket.TYPE, SwingWingsPacket.STREAM_CODEC, ModNetwork::handleSwingWings);
        registrar.playToServer(ToggleWingsFlightPacket.TYPE, ToggleWingsFlightPacket.STREAM_CODEC, ModNetwork::handleToggleWingsFlight);
        registrar.playToServer(DrinkBloodBlockPacket.TYPE, DrinkBloodBlockPacket.STREAM_CODEC, ModNetwork::handleDrinkBloodBlock);
        registrar.playToServer(SetWingStylePacket.TYPE, SetWingStylePacket.STREAM_CODEC, ModNetwork::handleSetWingStyle);
        registrar.playToServer(SetFaceCustomizationPacket.TYPE, SetFaceCustomizationPacket.STREAM_CODEC, ModNetwork::handleSetFaceCustomization);
        registrar.playToClient(SyncBatWingsPacket.TYPE, SyncBatWingsPacket.STREAM_CODEC, ModNetwork::handleSyncBatWings);
        registrar.playToClient(SyncFaceCustomizationPacket.TYPE, SyncFaceCustomizationPacket.STREAM_CODEC, ModNetwork::handleSyncFaceCustomization);
        registrar.playToClient(SyncBloodMoonPacket.TYPE, SyncBloodMoonPacket.STREAM_CODEC, ModNetwork::handleSyncBloodMoon);
        registrar.playToClient(DraculaEventPacket.TYPE, DraculaEventPacket.STREAM_CODEC, ModNetwork::handleDraculaEvent);
        registrar.playToClient(SyncKingDataPacket.TYPE, SyncKingDataPacket.STREAM_CODEC, ModNetwork::handleSyncKingData);
    }

    public static void sendBloodMoon(ServerPlayer player, boolean active) {
        PacketDistributor.sendToPlayer(player, new SyncBloodMoonPacket(active));
    }

    public static void sendBloodMoonToAll(net.minecraft.server.MinecraftServer server, boolean active) {
        SyncBloodMoonPacket pkt = new SyncBloodMoonPacket(active);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, pkt);
        }
    }

    private static void handleSyncBloodMoon(SyncBloodMoonPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> com.never_albert.vampirismadditions.bloodmoon.BloodMoonClientState.setActive(msg.active()));
    }

    public static void sendDraculaEventAdd(ServerPlayer player, java.util.UUID id, float pct, com.never_albert.vampirismadditions.entity.dracula.FightStage stage, boolean invulnerable) {
        PacketDistributor.sendToPlayer(player, new DraculaEventPacket(0, id.getMostSignificantBits(), id.getLeastSignificantBits(), pct, stage.ordinal(), invulnerable));
    }

    public static void sendDraculaEventUpdate(ServerPlayer player, java.util.UUID id, float pct, com.never_albert.vampirismadditions.entity.dracula.FightStage stage, boolean invulnerable) {
        PacketDistributor.sendToPlayer(player, new DraculaEventPacket(1, id.getMostSignificantBits(), id.getLeastSignificantBits(), pct, stage.ordinal(), invulnerable));
    }

    public static void sendDraculaEventRemove(ServerPlayer player, java.util.UUID id) {
        PacketDistributor.sendToPlayer(player, new DraculaEventPacket(2, id.getMostSignificantBits(), id.getLeastSignificantBits(), 0.0F, 0, false));
    }

    private static void handleDraculaEvent(DraculaEventPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> com.never_albert.vampirismadditions.client.DraculaEventOverlay.handlePacket(
            msg.op(),
            new java.util.UUID(msg.idMost(), msg.idLeast()),
            msg.percentage(),
            com.never_albert.vampirismadditions.entity.dracula.FightStage.byOrdinal(msg.stageOrdinal()),
            msg.invulnerable()
        ));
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
        syncFaceToTrackingAndSelf(player);
        syncKingToTrackingAndSelf(player);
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
        var face = ModAttachments.getFaceCustomization(player);
        PacketDistributor.sendToPlayer(target, new SyncFaceCustomizationPacket(
            player.getId(), face.getEyePosition(), face.getFangPosition(), face.isHideEyes(), face.isHideFangs()
        ));
        var king = ModAttachments.getKingData(player);
        PacketDistributor.sendToPlayer(target, new SyncKingDataPacket(
            player.getId(), king.isKing(), king.isMarshall(), king.getRoyalSkillPoints(), king.getExtraRegularSkillPoints()
        ));
    }

    public static void syncKingToTrackingAndSelf(ServerPlayer player) {
        var king = ModAttachments.getKingData(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SyncKingDataPacket(
            player.getId(), king.isKing(), king.isMarshall(), king.getRoyalSkillPoints(), king.getExtraRegularSkillPoints()
        ));
    }

    private static void handleSyncKingData(SyncKingDataPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var level = ctx.player().level();
            Entity entity = level.getEntity(msg.entityId());
            if (entity instanceof Player target) {
                var king = ModAttachments.getKingData(target);
                king.setKing(msg.isKing());
                king.setMarshall(msg.isMarshall());
                king.setRoyalSkillPoints(msg.royalSkillPoints());
                king.setExtraRegularSkillPoints(msg.extraRegularSkillPoints());
            }
        });
    }

    public static void syncFaceToTrackingAndSelf(ServerPlayer player) {
        var face = ModAttachments.getFaceCustomization(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SyncFaceCustomizationPacket(
            player.getId(), face.getEyePosition(), face.getFangPosition(), face.isHideEyes(), face.isHideFangs()
        ));
    }

    private static void handleSetWingStyle(SetWingStylePacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            WingStyle[] styles = WingStyle.values();
            if (msg.styleOrdinal() < 0 || msg.styleOrdinal() >= styles.length) return;
            BatWingsData data = ModAttachments.getBatWings(player);
            data.setWingStyle(styles[msg.styleOrdinal()]);
            syncToTrackingAndSelf(player);
        });
    }

    private static void handleSetFaceCustomization(SetFaceCustomizationPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            var face = ModAttachments.getFaceCustomization(player);
            face.setEyePosition(msg.eyePosition());
            face.setFangPosition(msg.fangPosition());
            face.setHideEyes(msg.hideEyes());
            face.setHideFangs(msg.hideFangs());
            syncFaceToTrackingAndSelf(player);
        });
    }

    private static void handleSyncFaceCustomization(SyncFaceCustomizationPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var level = ctx.player().level();
            Entity entity = level.getEntity(msg.entityId());
            if (entity instanceof Player target) {
                var face = ModAttachments.getFaceCustomization(target);
                face.setEyePosition(msg.eyePosition());
                face.setFangPosition(msg.fangPosition());
                face.setHideEyes(msg.hideEyes());
                face.setHideFangs(msg.hideFangs());
            }
        });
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

    private static void handleDrinkBloodBlock(DrinkBloodBlockPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                tryDrinkBloodBlock(player, BlockPos.of(msg.posLong()));
            }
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

    public record DrinkBloodBlockPacket(long posLong) implements CustomPacketPayload {
        public static final Type<DrinkBloodBlockPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "drink_blood_block"));
        public static final StreamCodec<ByteBuf, DrinkBloodBlockPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, DrinkBloodBlockPacket::posLong,
            DrinkBloodBlockPacket::new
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

    public record SetWingStylePacket(int styleOrdinal) implements CustomPacketPayload {
        public static final Type<SetWingStylePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "set_wing_style"));
        public static final StreamCodec<ByteBuf, SetWingStylePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetWingStylePacket::styleOrdinal,
            SetWingStylePacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetFaceCustomizationPacket(int eyePosition, int fangPosition, boolean hideEyes, boolean hideFangs) implements CustomPacketPayload {
        public static final Type<SetFaceCustomizationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "set_face_customization"));
        public static final StreamCodec<ByteBuf, SetFaceCustomizationPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetFaceCustomizationPacket::eyePosition,
            ByteBufCodecs.VAR_INT, SetFaceCustomizationPacket::fangPosition,
            ByteBufCodecs.BOOL, SetFaceCustomizationPacket::hideEyes,
            ByteBufCodecs.BOOL, SetFaceCustomizationPacket::hideFangs,
            SetFaceCustomizationPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncFaceCustomizationPacket(int entityId, int eyePosition, int fangPosition, boolean hideEyes, boolean hideFangs) implements CustomPacketPayload {
        public static final Type<SyncFaceCustomizationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "sync_face_customization"));
        public static final StreamCodec<ByteBuf, SyncFaceCustomizationPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncFaceCustomizationPacket::entityId,
            ByteBufCodecs.VAR_INT, SyncFaceCustomizationPacket::eyePosition,
            ByteBufCodecs.VAR_INT, SyncFaceCustomizationPacket::fangPosition,
            ByteBufCodecs.BOOL, SyncFaceCustomizationPacket::hideEyes,
            ByteBufCodecs.BOOL, SyncFaceCustomizationPacket::hideFangs,
            SyncFaceCustomizationPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncBloodMoonPacket(boolean active) implements CustomPacketPayload {
        public static final Type<SyncBloodMoonPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "sync_blood_moon"));
        public static final StreamCodec<ByteBuf, SyncBloodMoonPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SyncBloodMoonPacket::active,
            SyncBloodMoonPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncKingDataPacket(int entityId, boolean isKing, boolean isMarshall, int royalSkillPoints, int extraRegularSkillPoints) implements CustomPacketPayload {
        public static final Type<SyncKingDataPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "sync_king_data"));
        public static final StreamCodec<ByteBuf, SyncKingDataPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncKingDataPacket::entityId,
            ByteBufCodecs.BOOL, SyncKingDataPacket::isKing,
            ByteBufCodecs.BOOL, SyncKingDataPacket::isMarshall,
            ByteBufCodecs.VAR_INT, SyncKingDataPacket::royalSkillPoints,
            ByteBufCodecs.VAR_INT, SyncKingDataPacket::extraRegularSkillPoints,
            SyncKingDataPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DraculaEventPacket(int op, long idMost, long idLeast, float percentage, int stageOrdinal, boolean invulnerable) implements CustomPacketPayload {
        public static final Type<DraculaEventPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "dracula_event"));
        public static final StreamCodec<ByteBuf, DraculaEventPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DraculaEventPacket::op,
            ByteBufCodecs.VAR_LONG, DraculaEventPacket::idMost,
            ByteBufCodecs.VAR_LONG, DraculaEventPacket::idLeast,
            ByteBufCodecs.FLOAT, DraculaEventPacket::percentage,
            ByteBufCodecs.VAR_INT, DraculaEventPacket::stageOrdinal,
            ByteBufCodecs.BOOL, DraculaEventPacket::invulnerable,
            DraculaEventPacket::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
