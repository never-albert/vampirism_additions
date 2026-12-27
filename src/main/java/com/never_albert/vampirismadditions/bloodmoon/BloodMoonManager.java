package com.never_albert.vampirismadditions.bloodmoon;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class BloodMoonManager {
    private static final long NIGHT_START = 13000L;
    private static final long NIGHT_END = 23000L;

    private BloodMoonManager() {}

    public static boolean isNight(ServerLevel level) {
        long timeOfDay = Math.floorMod(level.getDayTime(), 24000L);
        return timeOfDay >= NIGHT_START && timeOfDay < NIGHT_END;
    }

    public static boolean isActive(ServerLevel level) {
        return BloodMoonData.get(level).isActive();
    }

    public static void start(ServerLevel level) {
        BloodMoonData data = BloodMoonData.get(level);
        if (data.isActive()) return;
        data.setActive(true);
        data.setLastNightChecked(Math.floorDiv(level.getDayTime(), 24000L));

        Component msg = Component.translatable("message.vampirism_additions.bloodmoon.start")
            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(msg);
            player.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 0.5F, 0.7F);
        }
        com.never_albert.vampirismadditions.network.ModNetwork.sendBloodMoonToAll(level.getServer(), true);
    }

    public static void stop(ServerLevel level) {
        BloodMoonData data = BloodMoonData.get(level);
        if (!data.isActive()) return;
        data.setActive(false);

        Component msg = Component.translatable("message.vampirism_additions.bloodmoon.end")
            .withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(msg);
        }
        com.never_albert.vampirismadditions.network.ModNetwork.sendBloodMoonToAll(level.getServer(), false);
    }

    /**
     * Matches BOTH vampire players and vampire mobs/minions/converted creatures.
     */
    public static boolean isVampire(LivingEntity entity) {
        if (entity instanceof Player player) {
            return VampirePlayer.getOpt(player).map(v -> v.getLevel() > 0).orElse(false);
        }
        return VampirismAPI.factionRegistry().getFaction(entity) == VReference.VAMPIRE_FACTION;
    }
}
