package com.never_albert.vampirismadditions.heritage;

import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.entity.vampire.AdvancedVampireEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates heritage state transitions and associates vampire conversions with their sire.
 */
public final class HeritageManager {
    private HeritageManager() {}

    public static Optional<HeritageMembership> getMembership(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return Optional.empty();
        return getData(serverPlayer).getMembership(serverPlayer.getUUID());
    }

    public static Optional<HeritageMembership> getPendingMembership(ServerPlayer player) {
        return getData(player).getPendingMembership(player.getUUID());
    }

    public static void beginSanguinareCompletion(ServerPlayer player) {
        getData(player).beginPendingTransition(player.getUUID());
    }

    public static void cancelPendingTransition(ServerPlayer player) {
        getData(player).cancelPendingTransition(player.getUUID());
    }

    public static void completeVampireTransition(ServerPlayer player) {
        getData(player).completeVampireTransition(player);
    }

    public static void ensureVampireRecorded(ServerPlayer player) {
        HeritageWorldData data = getData(player);
        if (data.getMembership(player.getUUID()).isEmpty()) {
            data.ensureIndependentMembership(player);
        }
    }

    public static void prepareForIndependentConversion(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            getData(serverPlayer).prepare(serverPlayer.getUUID(), independentMembership());
        }
    }

    public static void runAwayFromHeritage(ServerPlayer player) {
        getData(player).runAwayFromHeritage(player);
    }

    public static void updatePlayerName(ServerPlayer player) {
        getData(player).updatePlayerName(player);
    }

    public static void leaveHeritage(ServerPlayer player) {
        getData(player).leaveHeritage(player.getUUID());
    }

    public static void prepareForVampireConversion(Player player, @Nullable IVampire vampire) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (vampire == null) {
            getData(serverPlayer).prepare(serverPlayer.getUUID(), independentMembership());
            return;
        }
        if (vampire instanceof IVampirePlayer vp && vp.getRepresentingPlayer() instanceof ServerPlayer parentPlayer) {
            HeritageWorldData parentData = getData(parentPlayer);
            parentData.ensureIndependentMembership(parentPlayer);
            HeritageMembership parentMembership = parentData.getMembership(parentPlayer.getUUID()).orElseThrow();
            getData(serverPlayer).prepare(serverPlayer.getUUID(), new HeritageMembership(
                parentMembership.heritageId(),
                HeritageOrigin.INHERITED,
                parentPlayer.getUUID(),
                parentMembership.namedNpc(),
                null
            ));
            return;
        }

        Entity entity = vampire.getRepresentingEntity();
        if (entity instanceof DraculaEntity) {
            getData(serverPlayer).prepare(serverPlayer.getUUID(), namedMembership("Dracula", null));
            return;
        }
        if (entity instanceof AdvancedVampireEntity adv) {
            String texName = adv.getTextureName();
            if (texName != null && !texName.isBlank()) {
                String supporterId = PredefinedHeritages.resolveSupporterId(texName);
                var predefined = PredefinedHeritages.getBySupporterOrMember(supporterId != null ? supporterId : texName);
                if (predefined.isPresent()) {
                    getData(serverPlayer).prepare(serverPlayer.getUUID(), namedMembership(predefined.get().id(), supporterId != null ? supporterId : texName));
                    return;
                }
            }
            if (adv.hasCustomName() && !adv.getCustomName().getString().isBlank()) {
                String custom = adv.getCustomName().getString();
                String supporterId = PredefinedHeritages.resolveSupporterId(custom);
                var predefined = PredefinedHeritages.getBySupporterOrMember(supporterId != null ? supporterId : custom);
                if (predefined.isPresent()) {
                    getData(serverPlayer).prepare(serverPlayer.getUUID(), namedMembership(predefined.get().id(), supporterId));
                } else {
                    getData(serverPlayer).prepare(serverPlayer.getUUID(), namedMembership(custom, null));
                }
                return;
            }
        }
        getData(serverPlayer).prepare(serverPlayer.getUUID(), independentMembership());
    }

    private static HeritageWorldData getData(ServerPlayer player) {
        return HeritageWorldData.getData(player.server);
    }

    private static HeritageMembership independentMembership() {
        return new HeritageMembership(UUID.randomUUID(), HeritageOrigin.INDEPENDENT, null, null, null);
    }

    private static HeritageMembership namedMembership(String namedNpc, @Nullable String parentNpcId) {
        return new HeritageMembership(HeritageWorldData.idForNamedNpc(namedNpc), HeritageOrigin.INHERITED, null, namedNpc, parentNpcId);
    }
}
